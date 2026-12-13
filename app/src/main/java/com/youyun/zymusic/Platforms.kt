package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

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
                coverUrl = "", durationMs = o.optLong("duration") * 1000,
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

    fun kugouRecommended(): List<NeteasePlaylist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/tag/playlist?format=json&plat=0&page=1&pagesize=30&tagid=0&sort=1")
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
                album = o.optString("album_name"), coverUrl = "",
                durationMs = o.optLong("duration") * 1000,
                source = "kugou", extraId = hash + "|" + o.optString("album_id")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouPlayUrl(extraId: String): Pair<String?, String> {
        val hash = extraId.substringBefore("|")
        val albumId = extraId.substringAfter("|", "")
        return runCatching {
            val body = get(
                "https://wwwapi.kugou.com/yy/index.php?r=play/getdata&hash=$hash&album_id=$albumId&mid=zyMusic&platid=4",
                mapOf("Cookie" to "kg_mid=zyMusic")
            )
            val data = JSONObject(body).optJSONObject("data")
            val url = data?.optString("play_url").orEmpty()
            if (url.isNotBlank()) url to "酷狗"
            else null to "酷狗拿不到播放地址（可能需登录/会员，扫码登录未接通）"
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

    // ---------- Spotify（匿名 token 搜索/歌单，完整播放受 DRM/Premium 限制，仅预览） ----------
    @Volatile private var spotifyToken: String = ""
    private fun spotifyAuth(): String {
        if (spotifyToken.isNotBlank()) return spotifyToken
        val body = get("https://open.spotify.com/get_access_token?reason=transport&productType=web_player")
        spotifyToken = JSONObject(body).optString("accessToken")
        return spotifyToken
    }
    fun spotifySearch(keyword: String): List<NeteaseTrack> = runCatching {
        val token = spotifyAuth(); if (token.isBlank()) return emptyList()
        val body = get(
            "https://api.spotify.com/v1/search?q=${enc(keyword)}&type=track&limit=30",
            mapOf("Authorization" to "Bearer $token")
        )
        val items = JSONObject(body).optJSONObject("tracks")?.optJSONArray("items") ?: return emptyList()
        (0 until items.length()).mapNotNull { i ->
            val o = items.optJSONObject(i) ?: return@mapNotNull null
            val artists = o.optJSONArray("artists")
            val artist = (0 until (artists?.length() ?: 0)).joinToString("/") { artists!!.optJSONObject(it)?.optString("name").orEmpty() }
            val album = o.optJSONObject("album")
            val cover = album?.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty()
            NeteaseTrack(
                id = 0, name = o.optString("name"), artists = artist,
                album = album?.optString("name").orEmpty(), coverUrl = cover,
                durationMs = o.optLong("duration_ms"), source = "spotify",
                extraId = o.optString("id") + "|" + o.optString("preview_url")
            )
        }
    }.getOrDefault(emptyList())

    fun spotifySearchPlaylists(keyword: String): List<NeteasePlaylist> = runCatching {
        val token = spotifyAuth(); if (token.isBlank()) return emptyList()
        val body = get(
            "https://api.spotify.com/v1/search?q=${enc(keyword)}&type=playlist&limit=20",
            mapOf("Authorization" to "Bearer $token")
        )
        val items = JSONObject(body).optJSONObject("playlists")?.optJSONArray("items") ?: return emptyList()
        (0 until items.length()).mapNotNull { i ->
            val o = items.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = i.toLong() + 1, name = o.optString("name"),
                coverUrl = o.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                trackCount = o.optJSONObject("tracks")?.optInt("total") ?: 0,
                playCount = 0, source = "spotify", extraId = o.optString("id")
            )
        }
    }.getOrDefault(emptyList())

    fun spotifyPlaylistTracks(playlistId: String): List<NeteaseTrack> = runCatching {
        val token = spotifyAuth(); if (token.isBlank()) return emptyList()
        val body = get(
            "https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=100",
            mapOf("Authorization" to "Bearer $token")
        )
        val items = JSONObject(body).optJSONArray("items") ?: return emptyList()
        (0 until items.length()).mapNotNull { i ->
            val o = items.optJSONObject(i)?.optJSONObject("track") ?: return@mapNotNull null
            val artists = o.optJSONArray("artists")
            val artist = (0 until (artists?.length() ?: 0)).joinToString("/") { artists!!.optJSONObject(it)?.optString("name").orEmpty() }
            val album = o.optJSONObject("album")
            NeteaseTrack(
                id = 0, name = o.optString("name"), artists = artist,
                album = album?.optString("name").orEmpty(),
                coverUrl = album?.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                durationMs = o.optLong("duration_ms"), source = "spotify",
                extraId = o.optString("id") + "|" + o.optString("preview_url")
            )
        }
    }.getOrDefault(emptyList())

    fun spotifyPlayUrl(extraId: String): Pair<String?, String> {
        val preview = extraId.substringAfter("|", "")
        return if (preview.isNotBlank() && preview != "null") preview to "Spotify 预览30秒"
        else null to "Spotify 完整播放受 Premium/DRM 限制，无预览地址"
    }

    // ---------- 汽水音乐（搜索尝试，加密流未接通） ----------
    fun sodaSearch(keyword: String): List<NeteaseTrack> = runCatching {
        val body = get(
            "https://api.qishui.com/luna/pc/search/track?q=${enc(keyword)}&aid=386088&device_platform=web",
            mapOf("Referer" to "https://www.qishui.com/")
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
