package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

object Bilibili {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
    const val REFERER = "https://www.bilibili.com/"

    @Volatile var loginCookie: String = ""
    @Volatile private var buvidCookie: String = ""
    @Volatile private var wbiMixinKey: String = ""
    @Volatile private var wbiKeyAt: Long = 0L

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun open(url: String, follow: Boolean = true): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.instanceFollowRedirects = follow
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Referer", REFERER)
        val cookie = listOf(buvidCookie, loginCookie).filter { it.isNotBlank() }.joinToString("; ")
        if (cookie.isNotBlank()) conn.setRequestProperty("Cookie", cookie)
        return conn
    }

    private fun getText(url: String): String {
        ensureBuvid()
        val conn = open(url)
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun getJson(url: String): JSONObject = JSONObject(getText(url))

    @Synchronized
    private fun ensureBuvid() {
        if (buvidCookie.isNotBlank()) return
        runCatching {
            val conn = URL("https://api.bilibili.com/x/frontend/finger/spi").openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Referer", REFERER)
            val data = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONObject("data")
            val b3 = data?.optString("b_3").orEmpty()
            val b4 = data?.optString("b_4").orEmpty()
            if (b3.isNotBlank()) {
                buvidCookie = "buvid3=$b3" + if (b4.isNotBlank()) "; buvid4=$b4" else ""
            }
        }
    }

    fun extractBvid(text: String): String? =
        Regex("""BV[0-9A-Za-z]{10}""").find(text)?.value

    private val shortLinkHosts = listOf("b23.tv", "bili2233.cn", "acg.tv")

    fun isBiliLink(text: String): Boolean {
        val t = text.lowercase()
        return extractBvid(text) != null || t.contains("bilibili.com") ||
            shortLinkHosts.any { t.contains(it) }
    }

    private fun resolveLink(text: String): String? {
        extractBvid(text)?.let { return it }
        val url = Regex("""https?://[^\s，。；;]+""").find(text)?.value ?: return null
        var current = url
        repeat(5) {
            extractBvid(current)?.let { return it }
            val conn = open(current, follow = false)
            val location = conn.getHeaderField("Location").orEmpty()
            runCatching { conn.disconnect() }
            if (location.isBlank()) return null
            current = if (location.startsWith("http")) location else URL(URL(current), location).toString()
        }
        return extractBvid(current)
    }

    fun fetchTracks(link: String): List<NeteaseTrack> {
        val bvid = resolveLink(link) ?: return emptyList()
        val root = runCatching {
            getJson("https://api.bilibili.com/x/web-interface/view?bvid=$bvid")
        }.getOrNull() ?: return emptyList()
        if (root.optInt("code") != 0) return emptyList()
        val data = root.optJSONObject("data") ?: return emptyList()
        val title = data.optString("title")
        val cover = data.optString("pic").replace("http://", "https://")
        val owner = data.optJSONObject("owner")?.optString("name").orEmpty().ifBlank { "哔哩哔哩" }
        val pages = data.optJSONArray("pages")
        val parts = mutableListOf<Triple<Long, String, Long>>()
        if (pages != null && pages.length() > 0) {
            for (i in 0 until pages.length()) {
                val p = pages.optJSONObject(i) ?: continue
                val cid = p.optLong("cid")
                if (cid <= 0) continue
                parts.add(Triple(cid, p.optString("part"), p.optLong("duration") * 1000))
            }
        }
        if (parts.isEmpty()) {
            val cid = data.optLong("cid")
            if (cid > 0) parts.add(Triple(cid, "", data.optLong("duration") * 1000))
        }
        return parts.map { (cid, part, durationMs) ->
            NeteaseTrack(
                id = 0L,
                name = if (parts.size > 1 && part.isNotBlank()) part else title,
                artists = owner,
                album = "哔哩哔哩",
                coverUrl = cover,
                durationMs = durationMs,
                source = "bilibili",
                extraId = "$bvid|$cid"
            )
        }.filter { it.name.isNotBlank() }
    }

    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    @Synchronized
    private fun mixinKey(): String {
        if (wbiMixinKey.isNotBlank() && System.currentTimeMillis() - wbiKeyAt < 6 * 3600_000L) {
            return wbiMixinKey
        }
        val nav = runCatching { getJson("https://api.bilibili.com/x/web-interface/nav") }.getOrNull()
        val wbi = nav?.optJSONObject("data")?.optJSONObject("wbi_img")
        val imgKey = wbi?.optString("img_url").orEmpty().substringAfterLast("/").substringBefore(".")
        val subKey = wbi?.optString("sub_url").orEmpty().substringAfterLast("/").substringBefore(".")
        if (imgKey.isBlank() || subKey.isBlank()) return ""
        val raw = imgKey + subKey
        val order = intArrayOf(
            46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
            27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
            37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
            22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
        )
        wbiMixinKey = order.filter { it < raw.length }.map { raw[it] }.joinToString("").take(32)
        wbiKeyAt = System.currentTimeMillis()
        return wbiMixinKey
    }

    private fun wbiSign(params: Map<String, String>): String {
        val key = mixinKey()
        val all = params.toMutableMap()
        all["wts"] = (System.currentTimeMillis() / 1000).toString()
        val query = all.entries.sortedBy { it.key }.joinToString("&") { (k, v) ->
            "$k=${enc(v.filter { c -> c !in "!'()*" })}"
        }
        if (key.isBlank()) return query
        return query + "&w_rid=" + md5Hex(query + key)
    }

    private fun resolveCid(bvid: String): String {
        val root = runCatching {
            getJson("https://api.bilibili.com/x/player/pagelist?bvid=$bvid")
        }.getOrNull() ?: return ""
        val first = root.optJSONArray("data")?.optJSONObject(0) ?: return ""
        val cid = first.optLong("cid")
        return if (cid > 0) cid.toString() else ""
    }

    fun playUrl(extraId: String): Pair<String?, String> {
        if (extraId.startsWith("au:")) return audioPlayUrl(extraId.removePrefix("au:"))
        val bvid = extraId.substringBefore("|")
        var cid = extraId.substringAfter("|", "")
        if (bvid.isBlank()) return null to "哔哩哔哩缺少视频标识"
        if (cid.isBlank()) cid = resolveCid(bvid)
        if (cid.isBlank()) return null to "哔哩哔哩拿不到分P信息"
        val params = linkedMapOf(
            "bvid" to bvid, "cid" to cid,
            "qn" to "127", "fnval" to "4048", "fnver" to "0", "fourk" to "1"
        )
        val attempts = listOf(
            "https://api.bilibili.com/x/player/wbi/playurl?" + wbiSign(params),
            "https://api.bilibili.com/x/player/playurl?" + params.entries.joinToString("&") { "${it.key}=${it.value}" }
        )
        var lastMessage = ""
        for (url in attempts) {
            val root = runCatching { getJson(url) }.getOrNull() ?: continue
            if (root.optInt("code") != 0) {
                lastMessage = root.optString("message")
                continue
            }
            val data = root.optJSONObject("data") ?: continue
            val dash = data.optJSONObject("dash")
            if (dash != null) {
                val candidates = mutableListOf<Triple<String, Long, String>>()
                dash.optJSONObject("flac")?.optJSONObject("audio")?.let { a ->
                    val u = a.optString("baseUrl").ifBlank { a.optString("base_url") }
                    if (u.isNotBlank()) candidates.add(Triple(u, a.optLong("bandwidth") + 10_000_000L, "哔哩哔哩 · Hi-Res"))
                }
                val dolby = dash.optJSONObject("dolby")?.optJSONArray("audio")
                if (dolby != null) {
                    for (i in 0 until dolby.length()) {
                        val a = dolby.optJSONObject(i) ?: continue
                        val u = a.optString("baseUrl").ifBlank { a.optString("base_url") }
                        if (u.isNotBlank()) candidates.add(Triple(u, a.optLong("bandwidth") + 5_000_000L, "哔哩哔哩 · 杜比"))
                    }
                }
                val audio = dash.optJSONArray("audio")
                if (audio != null) {
                    for (i in 0 until audio.length()) {
                        val a = audio.optJSONObject(i) ?: continue
                        val u = a.optString("baseUrl").ifBlank { a.optString("base_url") }
                        if (u.isBlank()) continue
                        val kbps = (a.optLong("bandwidth") / 1000).toInt()
                        candidates.add(Triple(u, a.optLong("bandwidth"), "哔哩哔哩 · ${kbps}kbps"))
                    }
                }
                val best = candidates.maxByOrNull { it.second }
                if (best != null) return best.first to best.third
            }
            val durl = data.optJSONArray("durl")?.optJSONObject(0)?.optString("url").orEmpty()
            if (durl.isNotBlank()) return durl to "哔哩哔哩"
        }
        return null to "哔哩哔哩拿不到音频流" +
            if (lastMessage.isNotBlank()) "（$lastMessage，可能需登录/会员或地区受限）" else "（可能需登录/会员或地区受限）"
    }

    fun lyrics(extraId: String): List<Netease.LyricLine> {
        if (extraId.startsWith("au:")) return emptyList()
        val bvid = extraId.substringBefore("|")
        var cid = extraId.substringAfter("|", "")
        if (bvid.isBlank()) return emptyList()
        if (cid.isBlank()) cid = resolveCid(bvid)
        if (cid.isBlank()) return emptyList()
        val root = runCatching {
            getJson("https://api.bilibili.com/x/player/v2?bvid=$bvid&cid=$cid")
        }.getOrNull() ?: return emptyList()
        val subtitles = root.optJSONObject("data")?.optJSONObject("subtitle")
            ?.optJSONArray("subtitles") ?: return emptyList()
        if (subtitles.length() == 0) return emptyList()
        var chosen: JSONObject? = null
        var chosenRank = Int.MAX_VALUE
        for (i in 0 until subtitles.length()) {
            val item = subtitles.optJSONObject(i) ?: continue
            val lan = item.optString("lan").lowercase()
            if (lan.contains("ai")) continue
            if (item.optInt("ai_type", 0) != 0) continue
            val rank = when {
                lan == "zh-cn" -> 0
                lan == "zh-hans" -> 1
                lan.startsWith("zh") -> 2
                else -> continue
            }
            if (rank < chosenRank) {
                chosen = item
                chosenRank = rank
                if (rank == 0) break
            }
        }
        val sub = chosen ?: return emptyList()
        var subUrl = sub.optString("subtitle_url")
        if (subUrl.startsWith("//")) subUrl = "https:$subUrl"
        if (subUrl.isBlank()) return emptyList()
        val body = runCatching { JSONObject(getText(subUrl)) }.getOrNull() ?: return emptyList()
        val lines = body.optJSONArray("body") ?: return emptyList()
        return (0 until lines.length()).mapNotNull { i ->
            val line = lines.optJSONObject(i) ?: return@mapNotNull null
            val text = line.optString("content").trim()
            if (text.isBlank()) null
            else Netease.LyricLine(timeMs = (line.optDouble("from") * 1000).toLong(), text = text)
        }.sortedBy { it.timeMs }
    }

    data class QrTicket(val url: String, val key: String)

    sealed class QrState {
        object Waiting : QrState()
        object Scanned : QrState()
        object Expired : QrState()
        data class Success(val cookie: String) : QrState()
        data class Failed(val message: String) : QrState()
    }

    fun createQr(): QrTicket {
        val root = getJson("https://passport.bilibili.com/x/passport-login/web/qrcode/generate")
        val data = root.optJSONObject("data") ?: throw IllegalStateException("二维码生成失败")
        val url = data.optString("url")
        val key = data.optString("qrcode_key")
        if (url.isBlank() || key.isBlank()) throw IllegalStateException("二维码生成失败")
        return QrTicket(url, key)
    }

    fun checkQr(ticket: QrTicket): QrState {
        ensureBuvid()
        val conn = open("https://passport.bilibili.com/x/passport-login/web/qrcode/poll?qrcode_key=" + enc(ticket.key))
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val setCookies = mutableListOf<String>()
        var i = 1
        while (true) {
            val headerKey = conn.getHeaderFieldKey(i) ?: break
            if (headerKey.equals("Set-Cookie", ignoreCase = true)) {
                conn.getHeaderField(i)?.substringBefore(";")?.trim()?.takeIf { it.isNotBlank() }?.let { setCookies.add(it) }
            }
            i++
        }
        runCatching { conn.disconnect() }
        val root = runCatching { JSONObject(body) }.getOrNull()
            ?: return QrState.Failed("哔哩哔哩登录轮询失败")
        val data = root.optJSONObject("data") ?: return QrState.Failed(root.optString("message").ifBlank { "哔哩哔哩登录失败" })
        if (data.optInt("code", -1) !in listOf(86090, 86101)) {
            AppLog.event(AppLog.LOGIN, "qr_poll", "platform" to "bilibili",
                "http" to code, "code" to data.optInt("code", -1),
                "message" to data.optString("message"))
        }
        return when (data.optInt("code", -1)) {
            0 -> {
                val cookie = setCookies.distinctBy { it.substringBefore("=") }.joinToString("; ")
                if (cookie.contains("SESSDATA=")) QrState.Success(cookie)
                else QrState.Failed("哔哩哔哩登录成功但没拿到登录凭证，请重试")
            }
            86038 -> QrState.Expired
            86090 -> QrState.Scanned
            86101 -> QrState.Waiting
            else -> QrState.Failed(data.optString("message").ifBlank { "哔哩哔哩登录失败" })
        }
    }

    data class Profile(val mid: Long, val nickname: String, val avatarUrl: String)

    fun fetchProfile(): Profile? {
        if (loginCookie.isBlank()) return null
        val root = runCatching { getJson("https://api.bilibili.com/x/web-interface/nav") }.getOrNull() ?: return null
        val data = root.optJSONObject("data") ?: return null
        if (!data.optBoolean("isLogin")) return null
        return Profile(
            mid = data.optLong("mid"),
            nickname = data.optString("uname"),
            avatarUrl = data.optString("face").replace("http://", "https://")
        )
    }

    fun fetchFavFolders(): List<NeteasePlaylist> {
        val profile = fetchProfile() ?: return emptyList()
        val result = mutableListOf<NeteasePlaylist>()
        runCatching {
            val root = getJson("https://api.bilibili.com/x/v3/fav/folder/created/list-all?up_mid=" + profile.mid)
            val list = root.optJSONObject("data")?.optJSONArray("list")
            if (list != null) {
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    val id = item.optLong("id")
                    val title = item.optString("title")
                    if (id <= 0 || title.isBlank()) continue
                    result.add(
                        NeteasePlaylist(
                            id = id, name = title,
                            coverUrl = item.optString("cover").replace("http://", "https://"),
                            trackCount = item.optInt("media_count"), playCount = 0L,
                            source = "bilibili"
                        )
                    )
                }
            }
        }
        var page = 1
        while (page <= 10) {
            val root = runCatching {
                getJson("https://api.bilibili.com/x/v3/fav/folder/collected/list?pn=$page&ps=20&up_mid=" + profile.mid)
            }.getOrNull() ?: break
            val data = root.optJSONObject("data") ?: break
            val list = data.optJSONArray("list") ?: break
            if (list.length() == 0) break
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val id = item.optLong("id")
                val title = item.optString("title")
                if (id <= 0 || title.isBlank()) continue
                result.add(
                    NeteasePlaylist(
                        id = id, name = title,
                        coverUrl = item.optString("cover").replace("http://", "https://"),
                        trackCount = item.optInt("media_count"), playCount = 0L,
                        subscribed = true, source = "bilibili"
                    )
                )
            }
            if (list.length() < 20) break
            page++
        }
        return result.distinctBy { it.id }.map { playlist ->
            if (playlist.coverUrl.isNotBlank()) playlist
            else {
                val cover = runCatching {
                    val root = getJson(
                        "https://api.bilibili.com/x/v3/fav/resource/list?media_id=${playlist.id}&pn=1&ps=1&platform=web"
                    )
                    root.optJSONObject("data")?.optJSONArray("medias")
                        ?.optJSONObject(0)?.optString("cover").orEmpty()
                }.getOrDefault("")
                if (cover.isBlank()) playlist
                else playlist.copy(coverUrl = cover.replace("http://", "https://"))
            }
        }
    }

    private fun ensureLoginCookie() {
        if (loginCookie.isNotBlank()) return
        loginCookie = runCatching {
            AppContextHolder.context
                .getSharedPreferences("zymusic", android.content.Context.MODE_PRIVATE)
                .getString("bilibili_cookie", "") ?: ""
        }.getOrDefault("")
    }

    fun fetchFavInfo(mediaId: Long): NeteasePlaylist? {
        ensureLoginCookie()
        val root = runCatching {
            getJson("https://api.bilibili.com/x/v3/fav/resource/list?media_id=$mediaId&pn=1&ps=1&platform=web")
        }.getOrNull() ?: return null
        if (root.optInt("code") != 0) return null
        val info = root.optJSONObject("data")?.optJSONObject("info") ?: return null
        val title = info.optString("title")
        if (title.isBlank()) return null
        return NeteasePlaylist(
            id = mediaId,
            name = title,
            coverUrl = info.optString("cover").replace("http://", "https://"),
            trackCount = info.optInt("media_count"),
            playCount = 0L,
            source = "bilibili"
        )
    }

    fun seasonInfo(mid: String, seasonId: String): NeteasePlaylist? {
        ensureLoginCookie()
        val root = runCatching {
            getJson(
                "https://api.bilibili.com/x/polymer/web-space/seasons_archives_list" +
                    "?mid=$mid&season_id=$seasonId&sort_reverse=false&page_num=1&page_size=1"
            )
        }.getOrNull() ?: return null
        if (root.optInt("code") != 0) return null
        val meta = root.optJSONObject("data")?.optJSONObject("meta") ?: return null
        val title = meta.optString("name").ifBlank { meta.optString("title") }
        if (title.isBlank()) return null
        return NeteasePlaylist(
            id = seasonId.toLongOrNull() ?: seasonId.hashCode().toLong(),
            name = title,
            coverUrl = meta.optString("cover").ifBlank { meta.optString("pic") }
                .replace("http://", "https://"),
            trackCount = meta.optInt("total"),
            playCount = 0L,
            source = "bilibili",
            extraId = "hub:season:$mid:$seasonId"
        )
    }

    private fun audioTrackOf(data: JSONObject, fallbackSid: String): NeteaseTrack? {
        val sid = data.optLong("id").takeIf { it > 0 }?.toString()
            ?: data.optString("sid").ifBlank { fallbackSid }
        val title = data.optString("title").ifBlank { data.optString("name") }
        if (sid.isBlank() || title.isBlank()) return null
        var cover = data.optString("cover").ifBlank { data.optString("pic") }
        if (cover.startsWith("//")) cover = "https:$cover"
        val duration = data.optLong("duration")
        return NeteaseTrack(
            id = sid.toLongOrNull() ?: 0L,
            name = title,
            artists = data.optString("uname").ifBlank { data.optString("author") }
                .ifBlank { data.optJSONObject("up")?.optString("name").orEmpty() }
                .ifBlank { "哔哩哔哩" },
            album = "哔哩哔哩音频",
            coverUrl = cover.replace("http://", "https://"),
            durationMs = if (duration in 1..99999) duration * 1000 else duration,
            source = "bilibili",
            extraId = "au:$sid"
        )
    }

    fun audioTrack(sid: String): NeteaseTrack? {
        if (sid.isBlank()) return null
        ensureLoginCookie()
        val urls = listOf(
            "https://www.bilibili.com/audio/music-service-c/web/song/info?sid=$sid",
            "https://api.bilibili.com/audio/music-service-c/web/song/info?sid=$sid"
        )
        for (url in urls) {
            val root = runCatching { getJson(url) }.getOrNull() ?: continue
            if (root.optInt("code") != 0) continue
            val data = root.optJSONObject("data") ?: continue
            audioTrackOf(data, sid)?.let { return it }
        }
        return null
    }

    fun audioMenuTracks(menuId: String): Pair<NeteasePlaylist?, List<NeteaseTrack>> {
        if (menuId.isBlank()) return null to emptyList()
        ensureLoginCookie()
        var info: NeteasePlaylist? = null
        val infoRoot = runCatching {
            getJson("https://www.bilibili.com/audio/music-service-c/web/menu/info?sid=$menuId")
        }.getOrNull()
        if (infoRoot != null && infoRoot.optInt("code") == 0) {
            val data = infoRoot.optJSONObject("data")
            val title = data?.optString("title").orEmpty().ifBlank { data?.optString("name").orEmpty() }
            if (data != null && title.isNotBlank()) {
                var cover = data.optString("cover").ifBlank { data.optString("pic") }
                if (cover.startsWith("//")) cover = "https:$cover"
                info = NeteasePlaylist(
                    id = menuId.toLongOrNull() ?: menuId.hashCode().toLong(),
                    name = title,
                    coverUrl = cover.replace("http://", "https://"),
                    trackCount = data.optInt("songNum").takeIf { it > 0 } ?: data.optInt("total"),
                    playCount = 0L,
                    source = "bilibili",
                    extraId = "audio-menu:$menuId"
                )
            }
        }
        val tracks = mutableListOf<NeteaseTrack>()
        var page = 1
        while (page <= 50) {
            val urls = listOf(
                "https://www.bilibili.com/audio/music-service-c/web/menu/song?sid=$menuId&pn=$page&ps=100",
                "https://www.bilibili.com/audio/music-service-c/web/song/of-menu?sid=$menuId&pn=$page&ps=100"
            )
            var pageTracks = emptyList<NeteaseTrack>()
            for (url in urls) {
                val root = runCatching { getJson(url) }.getOrNull() ?: continue
                if (root.optInt("code") != 0) continue
                val data = root.optJSONObject("data")
                val arr = data?.optJSONArray("data") ?: data?.optJSONArray("list")
                    ?: data?.optJSONArray("songs") ?: root.optJSONArray("data")
                if (arr == null) continue
                pageTracks = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { audioTrackOf(it, "") }
                }
                if (pageTracks.isNotEmpty()) break
            }
            if (pageTracks.isEmpty()) break
            tracks.addAll(pageTracks)
            if (pageTracks.size < 100) break
            page++
        }
        return info to tracks.distinctBy { it.extraId }
    }

    private fun audioPlayUrl(sid: String): Pair<String?, String> {
        if (sid.isBlank()) return null to "哔哩哔哩音频缺少歌曲标识"
        ensureLoginCookie()
        var lastMessage = ""
        for (quality in listOf(2, 1, 0)) {
            val urls = listOf(
                "https://www.bilibili.com/audio/music-service-c/web/url?sid=$sid&privilege=2&quality=$quality",
                "https://api.bilibili.com/audio/music-service-c/web/url?sid=$sid&privilege=2&quality=$quality"
            )
            for (url in urls) {
                val root = runCatching { getJson(url) }.getOrNull() ?: continue
                if (root.optInt("code") != 0) {
                    lastMessage = root.optString("message").ifBlank { root.optString("msg") }
                    continue
                }
                val data = root.optJSONObject("data") ?: continue
                val cdns = data.optJSONArray("cdns")
                val stream = cdns?.optString(0).orEmpty()
                    .ifBlank { data.optString("url") }
                if (stream.startsWith("http")) {
                    return stream.replace("http://", "https://") to "哔哩哔哩音频"
                }
            }
        }
        return null to "哔哩哔哩音频拿不到播放地址" +
            if (lastMessage.isNotBlank()) "（$lastMessage，可能需登录/会员或地区受限）"
            else "（可能需登录/会员或地区受限）"
    }

    fun fetchFavTracks(mediaId: Long): List<NeteaseTrack> {
        ensureLoginCookie()
        val result = mutableListOf<NeteaseTrack>()
        var page = 1
        while (page <= 50) {
            val root = runCatching {
                getJson("https://api.bilibili.com/x/v3/fav/resource/list?media_id=$mediaId&pn=$page&ps=20&platform=web")
            }.getOrNull() ?: break
            if (root.optInt("code") != 0) break
            val data = root.optJSONObject("data") ?: break
            val medias = data.optJSONArray("medias") ?: break
            if (medias.length() == 0) break
            for (i in 0 until medias.length()) {
                val item = medias.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                val title = item.optString("title")
                if (bvid.isBlank() || title.isBlank() || title == "已失效视频") continue
                result.add(
                    NeteaseTrack(
                        id = 0L, name = title,
                        artists = item.optJSONObject("upper")?.optString("name").orEmpty().ifBlank { "哔哩哔哩" },
                        album = "哔哩哔哩",
                        coverUrl = item.optString("cover").replace("http://", "https://"),
                        durationMs = item.optLong("duration") * 1000,
                        source = "bilibili", extraId = bvid
                    )
                )
            }
            if (!data.optBoolean("has_more")) break
            page++
        }
        return result.distinctBy { it.extraId }
    }

    fun searchVideos(keyword: String): List<NeteaseTrack> {
        val params = linkedMapOf(
            "search_type" to "video", "keyword" to keyword, "page" to "1"
        )
        val attempts = listOf(
            "https://api.bilibili.com/x/web-interface/wbi/search/type?" + wbiSign(params),
            "https://api.bilibili.com/x/web-interface/search/type?" +
                params.entries.joinToString("&") { it.key + "=" + enc(it.value) }
        )
        for (url in attempts) {
            val root = runCatching { getJson(url) }.getOrNull() ?: continue
            if (root.optInt("code") != 0) continue
            val list = root.optJSONObject("data")?.optJSONArray("result") ?: continue
            val result = mutableListOf<NeteaseTrack>()
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                val title = item.optString("title")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&quot;", "\"").replace("&amp;", "&")
                    .replace("&#39;", "'").trim()
                if (bvid.isBlank() || title.isBlank()) continue
                var pic = item.optString("pic")
                if (pic.startsWith("//")) pic = "https:$pic"
                val durationParts = item.optString("duration").split(":").mapNotNull { it.toLongOrNull() }
                val durationMs = when (durationParts.size) {
                    3 -> (durationParts[0] * 3600 + durationParts[1] * 60 + durationParts[2]) * 1000
                    2 -> (durationParts[0] * 60 + durationParts[1]) * 1000
                    else -> 0L
                }
                result.add(
                    NeteaseTrack(
                        id = 0L, name = title,
                        artists = item.optString("author").ifBlank { "哔哩哔哩" },
                        album = "哔哩哔哩",
                        coverUrl = pic.replace("http://", "https://"),
                        durationMs = durationMs,
                        source = "bilibili", extraId = bvid
                    )
                )
            }
            if (result.isNotEmpty()) return result.distinctBy { it.extraId }
        }
        return emptyList()
    }

    private fun hubTrackFrom(item: JSONObject): NeteaseTrack? {
        val bvid = item.optString("bvid")
        val title = item.optString("title").ifBlank { item.optString("name") }
            .replace(Regex("<[^>]+>"), "").trim()
        if (bvid.isBlank() || title.isBlank() || title == "已失效视频") return null
        var pic = item.optString("pic").ifBlank { item.optString("cover") }
        if (pic.startsWith("//")) pic = "https:$pic"
        val duration = item.optLong("duration")
        return NeteaseTrack(
            id = 0L, name = title,
            artists = item.optJSONObject("owner")?.optString("name").orEmpty()
                .ifBlank { item.optJSONObject("upper")?.optString("name").orEmpty() }
                .ifBlank { item.optString("author") }
                .ifBlank { "哔哩哔哩" },
            album = "哔哩哔哩",
            coverUrl = pic.replace("http://", "https://"),
            durationMs = if (duration in 1..99999) duration * 1000 else duration,
            source = "bilibili", extraId = bvid
        )
    }

    private fun hubTrackList(root: JSONObject, vararg keys: String): List<NeteaseTrack> {
        val dataArray = root.optJSONArray("data")
        if (dataArray != null) {
            val list = (0 until dataArray.length()).mapNotNull { i ->
                dataArray.optJSONObject(i)?.let { hubTrackFrom(it) }
            }
            if (list.isNotEmpty()) return list.distinctBy { it.extraId }
        }
        val data = root.optJSONObject("data")
        for (key in keys) {
            val arr = data?.optJSONArray(key) ?: root.optJSONArray(key) ?: continue
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { hubTrackFrom(it) }
            }
            if (list.isNotEmpty()) return list.distinctBy { it.extraId }
        }
        return emptyList()
    }

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        val profile = runCatching { fetchProfile() }.getOrNull()
        if (profile != null) {
            runCatching {
                val result = mutableListOf<NeteasePlaylist>()
                var page = 1
                while (page <= 5) {
                    val root = runCatching {
                        getJson("https://api.bilibili.com/x/v3/fav/folder/collected/list?pn=$page&ps=20&up_mid=" + profile.mid)
                    }.getOrNull() ?: break
                    if (root.optInt("code") != 0) break
                    val list = root.optJSONObject("data")?.optJSONArray("list") ?: break
                    if (list.length() == 0) break
                    for (i in 0 until list.length()) {
                        val item = list.optJSONObject(i) ?: continue
                        val type = item.optInt("type")
                        val seasonId = item.optLong("season_id").takeIf { it > 0 }
                            ?: item.optLong("id")
                        val isSeason = type == 21 || item.has("season_id")
                        val title = item.optString("title").ifBlank { item.optString("name") }
                        if (!isSeason || seasonId <= 0 || title.isBlank()) continue
                        val mid = item.optJSONObject("upper")?.optLong("mid")?.takeIf { it > 0 }
                            ?: item.optLong("mid").takeIf { it > 0 } ?: profile.mid
                        result.add(
                            NeteasePlaylist(
                                id = seasonId, name = title,
                                coverUrl = item.optString("cover").ifBlank { item.optString("pic") }
                                    .replace("http://", "https://"),
                                trackCount = item.optInt("media_count").takeIf { it > 0 }
                                    ?: item.optInt("total"),
                                playCount = 0L, subscribed = true, source = "bilibili",
                                extraId = "hub:season:$mid:$seasonId"
                            )
                        )
                    }
                    if (list.length() < 20) break
                    page++
                }
                val seasons = result.distinctBy { it.extraId }
                if (seasons.isNotEmpty()) sections.add("哔哩哔哩 · 订阅合集" to seasons)
            }
            runCatching {
                sections.add(
                    "哔哩哔哩 · 稍后再看" to listOf(
                        NeteasePlaylist(
                            id = 0L, name = "稍后再看", coverUrl = "", trackCount = 0,
                            playCount = 0L, source = "bilibili", extraId = "hub:watchlater"
                        )
                    )
                )
            }
        }
        runCatching {
            val rankings = listOf(
                3 to "音乐区排行", 28 to "原创音乐", 31 to "翻唱", 30 to "VOCALOID·UTAU",
                194 to "电音", 59 to "演奏", 193 to "MV", 29 to "音乐现场"
            ).map { (rid, name) ->
                NeteasePlaylist(
                    id = rid.toLong(), name = name, coverUrl = "", trackCount = 0,
                    playCount = 0L, source = "bilibili", extraId = "hub:ranking:$rid"
                )
            }
            sections.add("哔哩哔哩 · 音乐区排行" to rankings)
        }
        runCatching {
            val folders = fetchFavFolders().filter { !it.subscribed }
            if (folders.isNotEmpty()) sections.add("哔哩哔哩 · 我的收藏夹" to folders)
        }
        return sections.filter { it.second.isNotEmpty() }
    }

    fun hubTracks(extraId: String): List<NeteaseTrack> = runCatching {
        ensureLoginCookie()
        when {
            extraId == "hub:watchlater" -> {
                val root = runCatching {
                    getJson("https://api.bilibili.com/x/v2/history/toview/web")
                }.getOrNull() ?: return@runCatching emptyList()
                if (root.optInt("code") != 0) return@runCatching emptyList()
                hubTrackList(root, "list", "to_view", "items")
            }
            extraId.startsWith("hub:ranking:") -> {
                val rid = extraId.substringAfterLast(":").toIntOrNull() ?: 3
                val urls = listOf(
                    "https://api.bilibili.com/x/web-interface/ranking/v2?rid=$rid&type=all",
                    "https://api.bilibili.com/x/web-interface/ranking/region?rid=$rid&day=3",
                    "https://api.bilibili.com/x/web-interface/newlist?rid=$rid&pn=1&ps=50&type=0"
                )
                var result = emptyList<NeteaseTrack>()
                for (url in urls) {
                    val root = runCatching { getJson(url) }.getOrNull() ?: continue
                    if (root.optInt("code") != 0) continue
                    result = hubTrackList(root, "list", "items", "archives")
                    if (result.isNotEmpty()) break
                }
                result
            }
            extraId.startsWith("hub:season:") -> {
                val parts = extraId.split(":")
                val mid = parts.getOrNull(2).orEmpty()
                val seasonId = parts.getOrNull(3).orEmpty()
                if (mid.isBlank() || seasonId.isBlank()) return@runCatching emptyList()
                val result = mutableListOf<NeteaseTrack>()
                var page = 1
                while (page <= 50) {
                    val root = runCatching {
                        getJson(
                            "https://api.bilibili.com/x/polymer/web-space/seasons_archives_list" +
                                "?mid=$mid&season_id=$seasonId&sort_reverse=false&page_num=$page&page_size=100"
                        )
                    }.getOrNull() ?: break
                    if (root.optInt("code") != 0) break
                    val tracks = hubTrackList(root, "archives", "list", "items")
                    if (tracks.isEmpty()) break
                    result.addAll(tracks)
                    val total = root.optJSONObject("data")?.optJSONObject("page")?.optInt("total") ?: 0
                    if (tracks.size < 100 || (total > 0 && result.size >= total)) break
                    page++
                }
                if (result.isNotEmpty()) return@runCatching result.distinctBy { it.extraId }
                val fallbacks = listOf(
                    "https://api.bilibili.com/x/space/season/list?mid=$mid&season_id=$seasonId&page_num=1&page_size=100",
                    "https://api.bilibili.com/x/series/archives?mid=$mid&series_id=$seasonId&only_normal=true&sort=desc&pn=1&ps=100"
                )
                for (url in fallbacks) {
                    val root = runCatching { getJson(url) }.getOrNull() ?: continue
                    if (root.optInt("code") != 0) continue
                    val tracks = hubTrackList(root, "archives", "list", "items")
                    if (tracks.isNotEmpty()) return@runCatching tracks
                }
                emptyList()
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
}
