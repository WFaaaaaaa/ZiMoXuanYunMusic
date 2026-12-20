package com.youyun.zymusic

import android.graphics.Bitmap
import android.util.Base64
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.GZIPInputStream
import javax.net.ssl.SSLSocketFactory

object Bodian {
    @Volatile var session: String = ""
    @Volatile var deviceId: String = ""

    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun uid(): String = session.split("|").getOrNull(0)?.takeIf { it.isNotBlank() } ?: "-1"
    private fun token(): String = session.split("|").getOrNull(1) ?: ""
    fun loggedIn(): Boolean = uid() != "-1" && token().isNotBlank()
    fun nickname(): String = session.split("|").getOrNull(2) ?: ""

    private fun dev(): String {
        if (deviceId.isBlank()) deviceId = UUID.randomUUID().toString().replace("-", "")
        return deviceId
    }

    private fun headers(auth: Boolean): Map<String, String> {
        val map = linkedMapOf(
            "User-Agent" to "Dart/3.3 (dart:io)",
            "plat" to "win", "channel" to "W1", "ver" to "1.1.7", "svrver" to "13",
            "api-ver" to "application/json", "brand" to "Windows", "net" to "wifi",
            "devid" to dev(), "qimei36" to dev(),
            "Content-Type" to "application/json", "Accept-Encoding" to "gzip"
        )
        if (auth && loggedIn()) {
            map["uid"] = uid()
            map["token"] = token()
        }
        return map
    }

    private fun sign(path: String, query: LinkedHashMap<String, String>, body: String = ""): String {
        val encoded = query.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        var seed = "kuwotest" + encoded.filter { it.isLetterOrDigit() }.toCharArray().sorted().joinToString("")
        if (body.isNotEmpty()) seed += md5Hex(body + "kuwotest")
        return md5Hex(seed + path)
    }

    private fun buildQuery(
        path: String, params: LinkedHashMap<String, String>,
        auth: Boolean, signed: Boolean, body: String = ""
    ): String {
        val query = LinkedHashMap(params)
        query["uid"] = if (auth) uid() else "-1"
        query["token"] = if (auth) token() else ""
        if (signed) {
            query["timestamp"] = System.currentTimeMillis().toString()
            query["sign"] = sign(path, query, body)
        }
        return query.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
    }

    private fun request(
        path: String, params: LinkedHashMap<String, String> = linkedMapOf(),
        auth: Boolean = true, signed: Boolean = false, body: String? = null, post: Boolean = false
    ): JSONObject {
        val query = buildQuery(path, params, auth, signed, body ?: "")
        if (body != null && !post) return JSONObject(getWithBody(path, query, body, auth))
        val conn = URL("https://bd-api.kuwo.cn$path?$query").openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        headers(auth).forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (post) {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.outputStream.use { it.write((body ?: "").toByteArray(Charsets.UTF_8)) }
        }
        val stream = if (conn.responseCode in 200..399) conn.inputStream else conn.errorStream
        val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
        val text = if (conn.contentEncoding?.contains("gzip", true) == true && bytes.isNotEmpty())
            GZIPInputStream(bytes.inputStream()).bufferedReader().use { it.readText() }
        else String(bytes, Charsets.UTF_8)
        return JSONObject(text.ifBlank { "{}" })
    }

    private fun getWithBody(path: String, query: String, body: String, auth: Boolean): String {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val socket = SSLSocketFactory.getDefault().createSocket("bd-api.kuwo.cn", 443)
        socket.soTimeout = 15000
        socket.use { s ->
            val out = s.getOutputStream()
            val head = StringBuilder()
            head.append("GET $path?$query HTTP/1.1\r\n")
            head.append("Host: bd-api.kuwo.cn\r\n")
            headers(auth).forEach { (k, v) -> head.append("$k: $v\r\n") }
            head.append("Content-Length: ${bodyBytes.size}\r\n")
            head.append("Connection: close\r\n\r\n")
            out.write(head.toString().toByteArray(Charsets.UTF_8))
            out.write(bodyBytes)
            out.flush()
            val input = BufferedInputStream(s.getInputStream())
            val headerBytes = ByteArrayOutputStream()
            var matched = 0
            while (true) {
                val b = input.read()
                if (b < 0) break
                headerBytes.write(b)
                matched = when {
                    matched == 0 && b == '\r'.code -> 1
                    matched == 1 && b == '\n'.code -> 2
                    matched == 2 && b == '\r'.code -> 3
                    matched == 3 && b == '\n'.code -> 4
                    else -> if (b == '\r'.code) 1 else 0
                }
                if (matched == 4) break
            }
            val headText = String(headerBytes.toByteArray(), Charsets.UTF_8)
            val raw = input.readBytes()
            val decoded = if (headText.contains("transfer-encoding: chunked", true)) dechunk(raw) else raw
            val plain = if (headText.contains("content-encoding: gzip", true) && decoded.isNotEmpty())
                GZIPInputStream(decoded.inputStream()).readBytes() else decoded
            return String(plain, Charsets.UTF_8)
        }
    }

    private fun dechunk(raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var pos = 0
        while (pos < raw.size) {
            var end = pos
            while (end + 1 < raw.size && !(raw[end] == '\r'.code.toByte() && raw[end + 1] == '\n'.code.toByte())) end++
            if (end + 1 >= raw.size) break
            val size = String(raw, pos, end - pos, Charsets.UTF_8).trim().substringBefore(';').toIntOrNull(16) ?: break
            if (size <= 0) break
            val start = end + 2
            out.write(raw, start, minOf(size, raw.size - start))
            pos = start + size + 2
        }
        return out.toByteArray()
    }

    private fun dataOf(root: JSONObject): JSONObject = root.optJSONObject("data") ?: JSONObject()
    private fun ok(root: JSONObject): Boolean = root.optInt("code", -1) == 200

    data class QrTicket(val key: String, val image: Bitmap?)
    sealed class QrState {
        object Waiting : QrState()
        object Scanned : QrState()
        object Expired : QrState()
        data class Success(val session: String) : QrState()
        data class Failed(val message: String) : QrState()
    }

    fun createQr(): QrTicket {
        val root = request("/api/ucenter/login/qrCode", auth = false, signed = true)
        val key = dataOf(root).optString("qrCode")
        val content = "https://bodian-oia.kuwo.cn/bodian/download.html?pageName=login_pc&pt=3&id=$key"
        val image = runCatching {
            val matrix = com.google.zxing.qrcode.QRCodeWriter()
                .encode(content, com.google.zxing.BarcodeFormat.QR_CODE, 640, 640)
            val bitmap = Bitmap.createBitmap(640, 640, Bitmap.Config.RGB_565)
            for (x in 0 until 640) for (y in 0 until 640) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
            bitmap
        }.getOrNull()
        return QrTicket(key, image)
    }

    fun checkQr(ticket: QrTicket): QrState = runCatching {
        val root = request(
            "/api/ucenter/login/qrCodeStatus",
            linkedMapOf("qrCode" to ticket.key), auth = false, signed = true
        )
        when (dataOf(root).optInt("status", -1)) {
            1 -> QrState.Waiting
            2 -> QrState.Expired
            3 -> exchange(ticket.key)
            else -> QrState.Failed("波点扫码状态异常")
        }
    }.getOrElse { QrState.Failed("波点扫码查询失败") }

    private fun exchange(key: String): QrState {
        val body = "{\"authType\":10,\"qrCode\":\"$key\"}"
        val root = request("/api/ucenter/users/login", auth = false, signed = true, body = body, post = true)
        if (root.optInt("code", -1) == 11027) return QrState.Scanned
        val data = dataOf(root)
        val token = data.optString("token")
        val user = data.optJSONObject("userInfo") ?: data.optJSONObject("user") ?: JSONObject()
        val id = listOf(
            data.optLong("id"), data.optLong("uid"), user.optLong("id"), user.optLong("uid")
        ).firstOrNull { it > 0 } ?: 0L
        if (token.isBlank() || id <= 0) return QrState.Failed("波点登录失败，请重试")
        val name = user.optString("nickname").replace("|", " ")
        return QrState.Success("$id|$token|$name")
    }

    private fun trackOf(o: JSONObject): NeteaseTrack? {
        val id = o.optLong("id")
        val name = o.optString("name").ifBlank { o.optString("songName") }
        if (id <= 0 || name.isBlank()) return null
        return NeteaseTrack(
            id = id, name = name,
            artists = o.optString("artist"),
            album = o.optString("album"),
            coverUrl = o.optString("albumPic").replace("http://", "https://"),
            durationMs = o.optLong("duration") * 1000,
            source = "bodian", extraId = id.toString()
        )
    }

    private fun tracksOf(arr: org.json.JSONArray?): List<NeteaseTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { trackOf(arr.optJSONObject(it) ?: JSONObject()) }
    }

    fun search(keyword: String): List<NeteaseTrack> = runCatching {
        val root = request(
            "/api/search/music/list",
            linkedMapOf("keyword" to keyword, "correct" to "1", "pn" to "0", "rn" to "50")
        )
        tracksOf(dataOf(root).optJSONArray("resultList"))
    }.getOrDefault(emptyList())

    fun searchPlaylists(keyword: String): List<NeteasePlaylist> = runCatching {
        val root = request(
            "/api/search/playlist/list",
            linkedMapOf("keyword" to keyword, "correct" to "1", "pn" to "0", "rn" to "30")
        )
        val arr = dataOf(root).optJSONArray("resultList") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("id")
            if (id <= 0) null else NeteasePlaylist(
                id = id, name = o.optString("name"),
                coverUrl = o.optString("pic").replace("http://", "https://"),
                trackCount = o.optInt("musicnum"), playCount = o.optLong("playnum"),
                source = "bodian", extraId = "4"
            )
        }
    }.getOrDefault(emptyList())

    fun searchAlbums(keyword: String): List<Netease.SearchAlbum> = runCatching {
        val root = request(
            "/api/search/album/list",
            linkedMapOf("keyword" to keyword, "correct" to "1", "pn" to "0", "rn" to "30")
        )
        val arr = dataOf(root).optJSONArray("resultList") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("albumId").takeIf { it > 0 } ?: o.optLong("id")
            if (id <= 0) null else Netease.SearchAlbum(
                id = id, name = o.optString("name"), artist = o.optString("artist"),
                coverUrl = o.optString("pic").ifBlank { o.optString("albumPic") }
                    .replace("http://", "https://"),
                source = "bodian", extraId = id.toString()
            )
        }
    }.getOrDefault(emptyList())

    fun searchArtists(keyword: String): List<Netease.SearchArtist> = runCatching {
        val root = request(
            "/api/search/artist/list",
            linkedMapOf("keyword" to keyword, "correct" to "1", "pn" to "0", "rn" to "30")
        )
        val arr = dataOf(root).optJSONArray("resultList") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("artistId").takeIf { it > 0 } ?: o.optLong("id")
            if (id <= 0) null else Netease.SearchArtist(
                id = id, name = o.optString("name"),
                avatarUrl = o.optString("pic").replace("http://", "https://"),
                albumCount = o.optInt("albumNum"), musicCount = o.optInt("songNum"),
                source = "bodian", extraId = id.toString()
            )
        }
    }.getOrDefault(emptyList())

    fun songDetail(id: Long): NeteaseTrack? = runCatching {
        trackOf(dataOf(request("/api/service/music/$id")))
    }.getOrNull()

    fun playlistTracks(id: Long, source: String): List<NeteaseTrack> = runCatching {
        val out = mutableListOf<NeteaseTrack>()
        var pn = 1
        while (pn <= 10) {
            val root = request(
                "/api/service/playlist/$id/musicList",
                linkedMapOf("source" to source.ifBlank { "4" }, "pn" to pn.toString(), "rn" to "100")
            )
            val data = dataOf(root)
            val page = tracksOf(data.optJSONArray("list"))
            out.addAll(page)
            val total = data.optInt("total")
            if (page.isEmpty() || (total > 0 && out.size >= total) || page.size < 100) break
            pn++
        }
        out.distinctBy { it.extraId }
    }.getOrDefault(emptyList())

    fun albumTracks(albumId: String): List<NeteaseTrack> = runCatching {
        val root = request(
            "/api/service/album/music/$albumId",
            linkedMapOf("pn" to "0", "rn" to "100")
        )
        tracksOf(dataOf(root).optJSONArray("resultList"))
    }.getOrDefault(emptyList())

    fun artistTracks(artistId: String): List<NeteaseTrack> = runCatching {
        val root = request(
            "/api/service/artist/music/$artistId",
            linkedMapOf("pn" to "0", "rn" to "100")
        )
        tracksOf(dataOf(root).optJSONArray("resultList"))
    }.getOrDefault(emptyList())

    private fun playlistOf(o: JSONObject, fallbackSource: String): NeteasePlaylist? {
        val id = o.optLong("id")
        if (id <= 0) return null
        val sourceType = o.optInt("sourceType", fallbackSource.toIntOrNull() ?: 4)
        return NeteasePlaylist(
            id = id, name = o.optString("name"),
            coverUrl = o.optString("pic").ifBlank { o.optString("cover") }
                .replace("http://", "https://"),
            trackCount = o.optInt("musicCount").takeIf { it > 0 } ?: o.optInt("musicnum"),
            playCount = o.optLong("playNum").takeIf { it > 0 } ?: o.optLong("playnum"),
            source = "bodian", extraId = sourceType.toString()
        )
    }

    fun userPlaylists(): List<NeteasePlaylist> {
        if (!loggedIn()) return emptyList()
        val out = mutableListOf<NeteasePlaylist>()
        runCatching {
            val fond = request(
                "/api/service/playlist/fond",
                linkedMapOf("userId" to uid(), "fromUid" to uid())
            )
            val fondId = dataOf(fond).optLong("id")
            if (fondId > 0) out.add(
                NeteasePlaylist(fondId, "我喜欢的音乐", "", 0, 0, source = "bodian", liked = true, extraId = "5")
            )
        }
        runCatching {
            val root = request(
                "/api/service/playlist/userCreate",
                linkedMapOf("userId" to uid(), "fromUid" to uid())
            )
            val arr = dataOf(root).optJSONArray("playLists")
            if (arr != null) for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { playlistOf(it, "5") }?.let { out.add(it) }
            }
        }
        runCatching {
            val root = request(
                "/api/service/collect/4/list",
                linkedMapOf("userId" to uid(), "fromUid" to uid(), "pn" to "1", "rn" to "50")
            )
            val arr = dataOf(root).optJSONArray("playLists")
            if (arr != null) for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optInt("sourceType") == 6) continue
                playlistOf(o, "4")?.let { out.add(it.copy(subscribed = true)) }
            }
        }
        return out.distinctBy { it.id }
    }

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val root = request("/api/service/home/module", linkedMapOf("moduleId" to "1"))
            val data = dataOf(root)
            val songList = data.optJSONArray("songList")
            val daily = mutableListOf<NeteasePlaylist>()
            if (songList != null) for (i in 0 until songList.length()) {
                val o = songList.optJSONObject(i) ?: continue
                val songs = tracksOf(o.optJSONArray("songs"))
                daily.add(
                    NeteasePlaylist(
                        id = 900000000L + i, name = o.optString("title").ifBlank { "波点日推" },
                        coverUrl = songs.firstOrNull()?.coverUrl ?: "",
                        trackCount = songs.size, playCount = 0,
                        source = "bodian", extraId = "hub:daily:$i"
                    )
                )
            }
            if (daily.isNotEmpty()) sections.add("波点日推" to daily)
        }
        runCatching {
            val root = request("/api/service/finds/playlist")
            val lists = dataOf(root).optJSONArray("lists")
            val playlists = mutableListOf<NeteasePlaylist>()
            if (lists != null) for (i in 0 until lists.length()) {
                val arr = lists.optJSONObject(i)?.optJSONArray("playLists") ?: continue
                for (j in 0 until arr.length()) {
                    arr.optJSONObject(j)?.let { playlistOf(it, "4") }?.let { playlists.add(it) }
                }
            }
            if (playlists.isNotEmpty()) sections.add("波点推荐歌单" to playlists.distinctBy { it.id }.take(18))
        }
        runCatching {
            val root = request("/api/service/music/recommendList")
            val songs = tracksOf(dataOf(root).optJSONArray("musicList"))
            if (songs.isNotEmpty()) sections.add(
                "波点电台" to listOf(
                    NeteasePlaylist(
                        id = 900000100L, name = "波点电台",
                        coverUrl = songs.firstOrNull()?.coverUrl ?: "",
                        trackCount = songs.size, playCount = 0,
                        source = "bodian", extraId = "hub:fm"
                    )
                )
            )
        }
        return sections
    }

    fun hubTracks(extraId: String): List<NeteaseTrack> = runCatching {
        when {
            extraId == "hub:fm" -> {
                val root = request("/api/service/music/recommendList")
                tracksOf(dataOf(root).optJSONArray("musicList"))
            }
            extraId.startsWith("hub:daily:") -> {
                val index = extraId.removePrefix("hub:daily:")
                val root = request("/api/service/home/aiPlaylistDetail", linkedMapOf("index" to index))
                tracksOf(dataOf(root).optJSONArray("musicList"))
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    fun playUrl(extraId: String): Pair<String?, String> {
        val musicId = extraId.toLongOrNull() ?: return null to "波点歌曲 ID 无效"
        return runCatching {
            val checkBody = "{\"musicId\":$musicId,\"freeSign\":\"\"}"
            val check = request(
                "/api/play/music/v2/checkRight",
                linkedMapOf("musicId" to musicId.toString(), "freeSign" to ""),
                signed = true, body = checkBody
            )
            if (check.optInt("code", -1) == 407) return null to "波点仅支持中国大陆网络播放"
            val status = dataOf(check).optInt("status", -1)
            if (status == 3) return null to "波点试听歌曲，登录有权益账号后可完整播放"
            if (status == 7 || status < 0) {
                return null to if (loggedIn()) "波点账号无此歌曲播放权益" else "波点歌曲需登录后播放"
            }
            val tiers = listOf(
                Triple("flac", "2000kflac", "无损 FLAC"),
                Triple("mp3", "320kmp3", "极高 320k"),
                Triple("mp3", "128kmp3", "标准 128k")
            )
            var lastError = "波点取链失败"
            for ((format, br, label) in tiers) {
                val body = "{\"devId\":\"${dev()}\",\"musicId\":$musicId,\"format\":\"$format\",\"br\":\"$br\",\"freeSign\":\"\"}"
                val root = request(
                    "/api/play/music/v2/audioUrl",
                    linkedMapOf(
                        "devId" to dev(), "musicId" to musicId.toString(),
                        "format" to format, "br" to br, "freeSign" to ""
                    ),
                    signed = true, body = body
                )
                val code = root.optInt("code", -1)
                if (code == 407) return null to "波点仅支持中国大陆网络播放"
                val url = dataOf(root).optString("audioHttpsUrl")
                    .ifBlank { dataOf(root).optString("audioUrl") }
                if (code == 200 && url.isNotBlank()) return url to label
                lastError = when (code) {
                    20018 -> "波点歌曲无播放权益"
                    11012 -> "波点登录已失效，请重新登录"
                    else -> "波点取链失败（$code）"
                }
            }
            null to lastError
        }.getOrElse { null to "波点取链失败" }
    }

    fun lyrics(extraId: String): List<Netease.LyricLine> = runCatching {
        val rid = extraId.filter { it.isDigit() }
        if (rid.isBlank()) return emptyList()
        val inner = "type=lyric&req=2&lrcx=1&rid=$rid&songname=&artist=&corp=kuwo&fromchannel=bodian"
        val q = Base64.encodeToString(inner.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val url = "https://mlyric.kuwo.cn/mobi.s?f=bodian&q=${enc(q)}&uid=${enc(uid())}&token=${enc(token())}"
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        headers(true).forEach { (k, v) -> if (k != "Accept-Encoding") conn.setRequestProperty(k, v) }
        val rawBytes = conn.inputStream.use { it.readBytes() }
        val text = if (conn.contentEncoding?.contains("gzip", true) == true && rawBytes.isNotEmpty())
            GZIPInputStream(rawBytes.inputStream()).bufferedReader().use { it.readText() }
        else String(rawBytes, Charsets.UTF_8)
        val content = JSONObject(text).optJSONObject("data")?.optString("content") ?: ""
        if (content.isBlank()) return emptyList()
        val decoded = String(Base64.decode(content, Base64.DEFAULT), Charsets.UTF_8)
        parseWordLyrics(decoded)
    }.getOrDefault(emptyList())

    private fun parseWordLyrics(text: String): List<Netease.LyricLine> {
        val factorMatch = Regex("""\[kuwo:([0-7]+)]""").find(text)
        val factors = factorMatch?.groupValues?.get(1)?.toIntOrNull(8) ?: 11
        val startFactor = factors / 10
        val durationFactor = factors % 10
        val wordOk = startFactor > 0 && durationFactor > 0
        val linePattern = Regex("""\[(\d+):(\d+)(?:\.(\d+))?]""")
        val pairPattern = Regex("""<(-?\d+),(-?\d+)>""")
        val lines = mutableListOf<Netease.LyricLine>()
        text.lineSequence().forEach { raw ->
            val match = linePattern.find(raw) ?: return@forEach
            val timeMs = match.groupValues[1].toLong() * 60000 +
                match.groupValues[2].toLong() * 1000 +
                match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull().let { it ?: 0L }
            val rest = raw.substring(match.range.last + 1)
            val plain = pairPattern.replace(rest, "").trim()
            if (plain.isBlank()) return@forEach
            val syllables = mutableListOf<Netease.LyricSyllable>()
            if (wordOk) {
                val parts = pairPattern.split(rest)
                val pairs = pairPattern.findAll(rest).toList()
                pairs.forEachIndexed { index, pair ->
                    val word = parts.getOrNull(index + 1) ?: ""
                    if (word.isEmpty()) return@forEachIndexed
                    val a = pair.groupValues[1].toLong()
                    val b = pair.groupValues[2].toLong()
                    val start = kotlin.math.abs((a + b) / (2.0 * startFactor)).toLong()
                    val duration = kotlin.math.abs((a - b) / (2.0 * durationFactor)).toLong()
                    syllables.add(
                        Netease.LyricSyllable(
                            startMs = timeMs + start,
                            endMs = timeMs + start + duration.coerceAtLeast(1),
                            text = word
                        )
                    )
                }
            }
            lines.add(Netease.LyricLine(timeMs = timeMs, text = plain, syllables = syllables))
        }
        return lines.sortedBy { it.timeMs }
    }
}
