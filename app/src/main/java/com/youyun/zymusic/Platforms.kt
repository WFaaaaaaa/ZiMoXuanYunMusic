package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.math.BigInteger
import java.security.MessageDigest
import java.util.UUID

object Platforms {
    private fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    @Volatile var kugouCookie: String = ""
    @Volatile var sodaCookie: String = ""

    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun cookieFields(cookie: String): Map<String, String> =
        cookie.split(';').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
        }.toMap()

    data class KugouQrTicket(val key: String, val image: android.graphics.Bitmap?, val device: Map<String, String>)
    sealed class KugouQrState {
        object Waiting : KugouQrState()
        object Scanned : KugouQrState()
        object Expired : KugouQrState()
        data class Success(val cookie: String) : KugouQrState()
        data class Failed(val message: String) : KugouQrState()
    }

    private fun kugouSignedGet(api: String, extra: Map<String, String>, device: Map<String, String>): JSONObject {
        val params = linkedMapOf(
            "dfid" to (device["dfid"]?.takeIf { it.isNotBlank() } ?: "-"),
            "mid" to (device["KUGOU_API_MID"]?.takeIf { it.isNotBlank() } ?: "-"),
            "uuid" to "-",
            "appid" to "1005",
            "clientver" to "11083",
            "clienttime" to (System.currentTimeMillis() / 1000).toString()
        ).apply { putAll(extra) }
        val salt = "NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt"
        params["signature"] = md5Hex(salt + params.entries.sortedBy { it.key }.joinToString("") { "${it.key}=${it.value}" } + salt)
        val query = params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        val cookieHeader = device.entries.filter { it.value.isNotBlank() }.joinToString("; ") { "${it.key}=${it.value}" }
        val body = get("$api?$query", mapOf(
            "User-Agent" to "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi",
            "dfid" to params.getValue("dfid"), "mid" to params.getValue("mid"),
            "clienttime" to params.getValue("clienttime"),
            "kg-rc" to "1", "kg-thash" to "5d816a0", "kg-rec" to "1",
            "kg-rf" to "B9EDA08A64250DEFFBCADDEE00F8F25F",
            "Cookie" to cookieHeader
        ))
        return JSONObject(body)
    }

    fun createKugouQr(): KugouQrTicket {
        val guid = UUID.randomUUID().toString().lowercase()
        val mid = BigInteger(1, MessageDigest.getInstance("MD5").digest(guid.toByteArray())).toString()
        val device = mapOf("KUGOU_API_GUID" to guid, "KUGOU_API_MID" to mid)
        val root = kugouSignedGet(
            "https://login-user.kugou.com/v2/qrcode",
            linkedMapOf(
                "appid" to "1001", "type" to "1", "plat" to "4",
                "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=1005&",
                "srcappid" to "2919"
            ), device
        )
        val data = root.optJSONObject("data") ?: root
        val key = data.optString("qrcode").ifBlank { data.optString("key") }
        check(key.isNotBlank()) { root.optString("error").ifBlank { "酷狗二维码创建失败" } }
        val img = data.optString("qrcode_img").substringAfter("base64,", "")
        val bitmap = runCatching {
            val bytes = android.util.Base64.decode(img, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
        return KugouQrTicket(key, bitmap, device)
    }

    fun checkKugouQr(ticket: KugouQrTicket): KugouQrState = runCatching {
        val root = kugouSignedGet(
            "https://login-user.kugou.com/v2/get_userinfo_qrcode",
            linkedMapOf(
                "plat" to "4", "srcappid" to "2919", "qrcode" to ticket.key,
                "dev" to (ticket.device["KUGOU_API_MID"] ?: "-")
            ), ticket.device
        )
        val data = root.optJSONObject("data") ?: root
        when (data.optInt("status", -99)) {
            1 -> KugouQrState.Waiting
            2, 3 -> KugouQrState.Scanned
            -1, 0, 5, 6 -> KugouQrState.Expired
            4 -> {
                val token = data.optString("token")
                val userId = data.optString("userid")
                if (token.isBlank() || userId.isBlank() || userId == "0") {
                    KugouQrState.Failed("酷狗扫码成功，但账号票据不完整")
                } else {
                    val fields = linkedMapOf<String, String>()
                    fields.putAll(ticket.device)
                    val it = data.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        val v = data.optString(k)
                        if (v.isNotBlank() && !v.startsWith("{") && !v.startsWith("[")) fields[k] = v
                    }
                    fields["token"] = token
                    fields["userid"] = userId
                    fields["kg_mid"] = ticket.device["KUGOU_API_MID"].orEmpty()
                    KugouQrState.Success(fields.entries.joinToString("; ") { "${it.key}=${it.value}" })
                }
            }
            else -> KugouQrState.Failed(root.optString("error").ifBlank { "酷狗登录状态异常" })
        }
    }.getOrElse { KugouQrState.Failed("酷狗登录请求失败：${it.message}") }

    fun kugouUserPlaylists(): List<NeteasePlaylist> {
        val fields = cookieFields(kugouCookie)
        val userId = fields["userid"].orEmpty(); val token = fields["token"].orEmpty()
        if (userId.isBlank() || token.isBlank()) return emptyList()
        val attempts = listOf(
            "https://gateway.kugou.com/pub/special/get_all_list",
            "https://gateway.kugou.com/v2/get_all_list"
        )
        for (api in attempts) {
            val list = runCatching {
                val root = kugouSignedGet(api, linkedMapOf(
                    "userid" to userId, "token" to token, "plat" to "4", "srcappid" to "2919"
                ), fields)
                val data = root.optJSONObject("data") ?: root
                val arr = data.optJSONArray("info") ?: data.optJSONArray("list") ?: root.optJSONArray("data")
                    ?: return@runCatching emptyList()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optLong("specialid").takeIf { it > 0 } ?: o.optLong("global_specialid")
                    if (id <= 0) return@mapNotNull null
                    NeteasePlaylist(
                        id = id,
                        name = o.optString("specialname").ifBlank { o.optString("name") },
                        coverUrl = o.optString("imgurl").ifBlank { o.optString("img") }.replace("{size}", "400"),
                        trackCount = o.optInt("songcount").takeIf { it > 0 } ?: o.optInt("count"),
                        playCount = o.optLong("playcount"), source = "kugou"
                    )
                }
            }.getOrDefault(emptyList())
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    // ---------- 酷狗 ----------
    fun kugouSearch(keyword: String): List<NeteaseTrack> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/song?format=json&keyword=${enc(keyword)}&page=1&pagesize=30&showtype=1")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
            NeteaseTrack(
                id = o.optLong("audio_id"), name = o.optString("songname"),
                artists = o.optString("singername"), album = o.optString("album_name"),
                coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                    .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                source = "kugou", extraId = hash + "|" + o.optString("album_id")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouSearchPlaylists(keyword: String): List<NeteasePlaylist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/special?format=json&keyword=${enc(keyword)}&page=1&pagesize=20")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = o.optLong("specialid"), name = o.optString("specialname"),
                coverUrl = o.optString("imgurl").replace("{size}", "400"),
                trackCount = o.optInt("songcount"), playCount = o.optLong("playcount"),
                source = "kugou"
            )
        }.filter { it.id > 0 }
    }.getOrDefault(emptyList())

    fun kugouSearchAlbums(keyword: String): List<Netease.SearchAlbum> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/album?format=json&keyword=${enc(keyword)}&page=1&pagesize=24")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            Netease.SearchAlbum(
                id = o.optLong("albumid"), name = o.optString("albumname"),
                artist = o.optString("singername"),
                coverUrl = o.optString("imgurl").replace("{size}", "400").replace("http://", "https://"),
                source = "kugou", extraId = o.optString("albumid")
            )
        }.filter { it.id > 0 && it.name.isNotBlank() }
    }.getOrDefault(emptyList())

    fun kugouSearchArtists(keyword: String): List<Netease.SearchArtist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/singer?format=json&keyword=${enc(keyword)}&page=1&pagesize=12")
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        val base = (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("singerid"); val name = o.optString("singername")
            if (id <= 0 || name.isBlank()) null else id to name
        }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        try {
            base.map { (id, name) ->
                pool.submit<Netease.SearchArtist> {
                    val info = runCatching {
                        JSONObject(get("http://mobilecdn.kugou.com/api/v3/singer/info?format=json&singerid=$id"))
                            .optJSONObject("data")
                    }.getOrNull()
                    Netease.SearchArtist(
                        id = id, name = name,
                        avatarUrl = info?.optString("imgurl").orEmpty()
                            .replace("{size}", "400").replace("http://", "https://"),
                        albumCount = info?.optInt("albumcount") ?: 0,
                        musicCount = info?.optInt("songcount") ?: 0,
                        source = "kugou", extraId = id.toString()
                    )
                }
            }.map { it.get() }
        } finally {
            pool.shutdown()
        }
    }.getOrDefault(emptyList())

    private fun kugouInfoTracks(url: String): List<NeteaseTrack> = runCatching {
        val info = JSONObject(get(url)).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
            val filename = o.optString("filename")
            NeteaseTrack(
                id = o.optLong("audio_id"),
                name = o.optString("songname").ifBlank { filename.substringAfter(" - ", filename) },
                artists = o.optString("singername").ifBlank { filename.substringBefore(" - ", "") },
                album = o.optString("album_name"),
                coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                    .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                source = "kugou", extraId = hash + "|" + o.optString("album_id")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouAlbumTracks(albumId: String): List<NeteaseTrack> =
        kugouInfoTracks("http://mobilecdn.kugou.com/api/v3/album/song?format=json&albumid=$albumId&page=1&pagesize=100")

    fun kugouArtistTracks(singerId: String): List<NeteaseTrack> =
        kugouInfoTracks("http://mobilecdn.kugou.com/api/v3/singer/song?format=json&singerid=$singerId&page=1&pagesize=50")

    fun sodaSearchAlbums(keyword: String): List<Netease.SearchAlbum> {
        val tracks = sodaSearch(keyword)
        return tracks.filter { it.album.isNotBlank() }
            .groupBy { it.album }
            .map { (album, list) ->
                Netease.SearchAlbum(
                    id = album.hashCode().toLong(), name = album,
                    artist = list.first().artists, coverUrl = list.first().coverUrl,
                    source = "soda", extraId = album
                )
            }
    }

    fun sodaSearchArtists(keyword: String): List<Netease.SearchArtist> {
        val tracks = sodaSearch(keyword)
        return tracks.filter { it.artists.isNotBlank() }
            .groupBy { it.artists }
            .map { (artist, list) ->
                Netease.SearchArtist(
                    id = artist.hashCode().toLong(), name = artist,
                    avatarUrl = list.first().coverUrl, albumCount = 0,
                    musicCount = list.size, source = "soda", extraId = artist
                )
            }
    }

    fun kugouRecommended(): List<NeteasePlaylist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/special?format=json&keyword=" + enc("热门") + "&page=1&pagesize=30")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = o.optLong("specialid"), name = o.optString("specialname"),
                coverUrl = o.optString("imgurl").replace("{size}", "400"),
                trackCount = o.optInt("songcount"), playCount = o.optLong("playcount"),
                source = "kugou"
            )
        }.filter { it.id > 0 }
    }.getOrDefault(emptyList())

    fun kugouPlaylistCover(id: Long): String = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/special/info?format=json&specialid=$id")
        val data = JSONObject(body).optJSONObject("data")
        data?.optString("imgurl").orEmpty()
            .ifBlank { data?.optString("img").orEmpty() }
            .replace("{size}", "480")
    }.getOrDefault("")

    fun kugouPlaylistTracks(id: Long): List<NeteaseTrack> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/special/song?format=json&specialid=$id&page=1&pagesize=100&area_code=1&version=9108&with_res_tag=1")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
            val filename = o.optString("filename")
            NeteaseTrack(
                id = o.optLong("audio_id"),
                name = filename.substringAfter(" - ", filename),
                artists = filename.substringBefore(" - ", ""),
                album = o.optString("album_name"),
                coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                    .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                source = "kugou", extraId = hash + "|" + o.optString("album_id")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouPlayUrl(extraId: String): Pair<String?, String> {
        val hash = extraId.substringBefore("|")
        val albumId = extraId.substringAfter("|", "")
        val fields = cookieFields(kugouCookie)
        val loggedIn = fields["token"].orEmpty().isNotBlank()
        if (loggedIn) {
            val signed = runCatching {
                val root = kugouSignedGet(
                    "https://wwwapi.kugou.com/yy/index.php",
                    linkedMapOf(
                        "r" to "play/getdata", "hash" to hash, "album_id" to albumId,
                        "platid" to "4", "srcappid" to "2919",
                        "userid" to fields["userid"].orEmpty(), "token" to fields["token"].orEmpty()
                    ), fields
                )
                root.optJSONObject("data")?.optString("play_url").orEmpty()
            }.getOrDefault("")
            if (signed.isNotBlank()) return signed to "酷狗"
        }
        return runCatching {
            val mid = fields["kg_mid"]?.takeIf { it.isNotBlank() } ?: "zyMusic"
            val cookieHeader = if (loggedIn) kugouCookie else "kg_mid=zyMusic"
            val body = get(
                "https://wwwapi.kugou.com/yy/index.php?r=play/getdata&hash=$hash&album_id=$albumId&mid=$mid&platid=4",
                mapOf("Cookie" to cookieHeader)
            )
            val data = JSONObject(body).optJSONObject("data")
            val url = data?.optString("play_url").orEmpty()
            if (url.isNotBlank()) url to "酷狗"
            else null to if (loggedIn) "酷狗拿不到播放地址（可能需会员或版权受限）" else "酷狗拿不到播放地址（可能需登录/会员，请在设置-音源扫码登录酷狗）"
        }.getOrElse { null to "酷狗播放请求失败：${it.message}" }
    }

    fun kugouLyrics(title: String, artist: String, extraId: String, durationMs: Long): List<Netease.LyricLine> = runCatching {
        val hash = extraId.substringBefore("|")
        val search = get("http://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=${enc("$artist-$title")}&duration=$durationMs&hash=$hash")
        val cand = JSONObject(search).optJSONArray("candidates")?.optJSONObject(0) ?: return emptyList()
        val id = cand.optString("id"); val key = cand.optString("accesskey")
        val body = get("http://krcs.kugou.com/download?ver=1&client=mobi&id=$id&accesskey=$key&fmt=lrc&charset=utf8")
        val content = JSONObject(body).optString("content")
        val lrc = String(android.util.Base64.decode(content, android.util.Base64.DEFAULT), Charsets.UTF_8)
        parseLrc(lrc)
    }.getOrDefault(emptyList())

    // ---------- 汽水音乐（搜索 + 加密流播放） ----------
    fun sodaSearch(keyword: String): List<NeteaseTrack> {
        val viaVolc = runCatching {
            val body = get(
                "https://api-vehicle.volcengine.com/v2/search/type?keyword=${enc(keyword)}" +
                    "&search_type=music&limit=30&real_offset=0&search_source=qishui",
                mapOf("User-Agent" to "SongguoMusic")
            )
            val list = JSONObject(body).optJSONObject("data")?.optJSONArray("list")
                ?: return@runCatching emptyList()
            (0 until list.length()).mapNotNull { i ->
                val o = list.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("item_id"); if (id.isBlank()) return@mapNotNull null
                NeteaseTrack(
                    id = 0, name = o.optString("title"),
                    artists = o.optJSONObject("author_info")?.optString("name").orEmpty(),
                    album = "", coverUrl = o.optString("cover_url"),
                    durationMs = o.optLong("duration") * 1000, source = "soda",
                    extraId = id
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
        if (viaVolc.isNotEmpty()) return viaVolc
        return runCatching {
            val body = get(
                "https://api.qishui.com/luna/pc/search/track?q=${enc(keyword)}&aid=386088&device_platform=web",
                mapOf("Referer" to "https://www.qishui.com/", "Cookie" to sodaCookie)
            )
            val root = JSONObject(body)
            val list = root.optJSONObject("data")?.optJSONArray("tracks")
                ?: root.optJSONArray("tracks") ?: return emptyList()
            (0 until list.length()).mapNotNull { i ->
                val o = list.optJSONObject(i) ?: return@mapNotNull null
                val track = o.optJSONObject("track") ?: o
                NeteaseTrack(
                    id = 0, name = track.optString("name"),
                    artists = track.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty(),
                    album = track.optJSONObject("album")?.optString("name").orEmpty(),
                    coverUrl = track.optJSONObject("album")?.optJSONObject("cover")?.optString("url").orEmpty(),
                    durationMs = track.optLong("duration"), source = "soda",
                    extraId = track.optString("id")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private data class SodaCandidate(
        val stream: SodaStream, val bitrate: Long, val durationMs: Long
    )

    private fun sodaCandidates(url: String, withCookie: Boolean): Pair<List<SodaCandidate>, Long> {
        val headers = mutableMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36",
            "Referer" to "https://www.qishui.com/"
        )
        if (withCookie && sodaCookie.isNotBlank()) headers["Cookie"] = sodaCookie
        val root = JSONObject(get(url, headers))
        val tp = root.optJSONObject("track_player")
            ?: root.optJSONObject("seo_track")?.optJSONObject("track_player")
            ?: return emptyList<SodaCandidate>() to 0L
        val track = root.optJSONObject("track")
            ?: root.optJSONObject("seo_track")?.optJSONObject("track")
        val trackDurationMs = track?.optLong("duration") ?: 0L
        val rawModel = tp.opt("video_model")
        val model = when (rawModel) {
            is JSONObject -> rawModel
            is String -> runCatching { JSONObject(rawModel) }.getOrNull()
            else -> null
        } ?: return emptyList<SodaCandidate>() to trackDurationMs
        val videoDurationMs = (model.optDouble("video_duration", 0.0) * 1000).toLong()
        val preview = tp.optLong("video_model_type") == 2L ||
            (trackDurationMs > 0 && videoDurationMs > 0 && videoDurationMs < trackDurationMs - 10_000)
        val rows = mutableListOf<JSONObject>()
        when (val list = model.opt("video_list")) {
            is org.json.JSONArray -> for (i in 0 until list.length()) {
                list.optJSONObject(i)?.let { rows.add(it) }
            }
            is JSONObject -> {
                val keys = list.keys()
                while (keys.hasNext()) list.optJSONObject(keys.next())?.let { rows.add(it) }
            }
        }
        val out = rows.mapNotNull { row ->
            val meta = row.optJSONObject("video_meta") ?: return@mapNotNull null
            val codec = meta.optString("codec_type").lowercase()
            if (codec !in listOf("aac", "mp3", "flac")) return@mapNotNull null
            val streamUrl = row.optString("main_url").ifBlank { row.optString("backup_url") }
            if (!streamUrl.startsWith("https://")) return@mapNotNull null
            val encInfo = row.optJSONObject("encrypt_info")
            val kid = encInfo?.optString("kid").orEmpty()
            val spade = encInfo?.optString("spade_a").orEmpty()
            val method = encInfo?.optString("encryption_method").orEmpty()
            val encrypted = encInfo?.optBoolean("encrypt") == true &&
                method.equals("cenc-aes-ctr", ignoreCase = true) &&
                kid.isNotBlank() && spade.isNotBlank()
            if (encInfo != null && encInfo.optBoolean("encrypt") && !encrypted) return@mapNotNull null
            SodaCandidate(
                stream = SodaStream(
                    url = streamUrl,
                    kidHex = if (encrypted) kid else "",
                    spadeA = if (encrypted) spade else "",
                    label = if (preview) "汽水音乐 · 试听" else "汽水音乐",
                    preview = preview
                ),
                bitrate = meta.optLong("bitrate"),
                durationMs = videoDurationMs
            )
        }
        return out to trackDurationMs
    }

    fun sodaResolve(extraId: String): Pair<SodaStream?, String> {
        if (extraId.isBlank()) return null to "汽水音乐缺少曲目标识"
        val id = enc(extraId)
        val attempts = listOf(
            "https://api.qishui.com/luna/track?device_platform=web&track_id=$id&aid=386088&media_type=track" to true,
            "https://api.qishui.com/luna/h5/track_v2?device_platform=web&track_id=$id&id=$id" to true,
            "https://api.qishui.com/luna/h5/seo_track?device_platform=web&track_id=$id&id=$id" to true
        )
        var previewBest: SodaCandidate? = null
        var lastError = ""
        for ((url, withCookie) in attempts) {
            val (candidates, _) = runCatching { sodaCandidates(url, withCookie) }
                .getOrElse { lastError = it.message.orEmpty(); emptyList<SodaCandidate>() to 0L }
            if (candidates.isEmpty()) continue
            val full = candidates.filter { !it.stream.preview }
            if (full.isNotEmpty()) {
                val best = full.maxWithOrNull(
                    compareBy<SodaCandidate> { it.bitrate }.thenBy { it.stream.encrypted }
                )!!
                return best.stream to best.stream.label
            }
            val bestPreview = candidates.maxWithOrNull(
                compareBy<SodaCandidate> { !it.stream.encrypted }.thenBy { it.bitrate }
            )!!
            if (previewBest == null || bestPreview.bitrate > previewBest!!.bitrate) {
                previewBest = bestPreview
            }
            if (sodaCookie.isNotBlank()) continue else break
        }
        previewBest?.let { return it.stream to it.stream.label }
        return null to if (sodaCookie.isBlank()) {
            "汽水音乐拿不到播放地址，请在设置-音源登录汽水音乐后重试"
        } else {
            "汽水音乐拿不到播放地址（可能需会员或版权受限）" +
                if (lastError.isNotBlank()) "：$lastError" else ""
        }
    }

    fun sodaPlayUrl(extraId: String): Pair<String?, String> {
        val (stream, label) = sodaResolve(extraId)
        return stream?.url to label
    }

    fun sodaLyrics(extraId: String): List<Netease.LyricLine> = runCatching {
        if (extraId.isBlank()) return emptyList()
        val headers = mutableMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36",
            "Referer" to "https://www.qishui.com/"
        )
        if (sodaCookie.isNotBlank()) headers["Cookie"] = sodaCookie
        val body = get(
            "https://api.qishui.com/luna/track?device_platform=web&track_id=${enc(extraId)}&aid=386088&media_type=track",
            headers
        )
        val content = JSONObject(body).optJSONObject("lyric")?.optString("content").orEmpty()
        if (content.isBlank()) return emptyList()
        val lineRegex = Regex("""\[(\d+),(\d+)]""")
        val sylRegex = Regex("""<(\d+),(\d+),\d+>([^<]*)""")
        val lines = content.lines().mapNotNull { raw ->
            val m = lineRegex.find(raw) ?: return@mapNotNull null
            val start = m.groupValues[1].toLong()
            val rest = raw.substring(m.range.last + 1)
            val syllables = sylRegex.findAll(rest).mapNotNull { sm ->
                val text = sm.groupValues[3]
                if (text.isEmpty()) null else Netease.LyricSyllable(
                    text = text,
                    startMs = start + sm.groupValues[1].toLong(),
                    endMs = start + sm.groupValues[1].toLong() + sm.groupValues[2].toLong()
                )
            }.toList()
            val text = if (syllables.isNotEmpty()) syllables.joinToString("") { it.text }.trim()
                else rest.replace(Regex("""<[^>]*>"""), "").trim()
            if (text.isBlank()) null
            else Netease.LyricLine(timeMs = start, text = text, syllables = syllables)
        }.sortedBy { it.timeMs }
        if (lines.isNotEmpty()) lines else parseLrc(content)
    }.getOrDefault(emptyList())

    fun parseLrc(lrc: String): List<Netease.LyricLine> {
        val regex = Regex("""\[(\d+):(\d+)(?:\.(\d+))?]""")
        return lrc.lines().mapNotNull { line ->
            val m = regex.find(line) ?: return@mapNotNull null
            val text = line.substring(m.range.last + 1).trim()
            if (text.isBlank()) return@mapNotNull null
            val ms = m.groupValues[1].toLong() * 60000 + m.groupValues[2].toLong() * 1000 +
                m.groupValues[3].padEnd(3, '0').take(3).toLongOrNull().let { it ?: 0 }
            Netease.LyricLine(timeMs = ms, text = text)
        }.sortedBy { it.timeMs }
    }
}
