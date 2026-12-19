package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
private fun md5(s: String) = MessageDigest.getInstance("MD5").digest(s.toByteArray())
    .joinToString("") { "%02x".format(it) }

private fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 15000
    conn.readTimeout = 15000
    conn.instanceFollowRedirects = true
    headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
    val stream = if (conn.responseCode in 200..399) conn.inputStream else conn.errorStream
    val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
    if (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
        return GZIPInputStream(bytes.inputStream()).bufferedReader().use { it.readText() }
    }
    return String(bytes, Charsets.UTF_8)
}

object Migu {
    @Volatile var token: String = ""

    private fun headers(): Map<String, String> {
        val map = linkedMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36",
            "Referer" to "https://music.migu.cn/v5/",
            "channel" to "014X031", "subchannel" to "014X031", "platform" to "H5",
            "version" to "6.8.8", "ua" to "Android_migu", "appId" to "1101000001"
        )
        if (token.isNotBlank()) {
            map["pacmtoken"] = token
            map["Cookie"] = "pacmtoken=$token"
        }
        return map
    }

    private fun getJson(url: String): JSONObject =
        runCatching { JSONObject(httpGet(url, headers())) }.getOrDefault(JSONObject())

    private fun trackOf(o: JSONObject): NeteaseTrack? {
        val contentId = o.optString("contentId")
        val copyrightId = o.optString("copyrightId")
        val name = o.optString("songName").ifBlank { o.optString("txt") }
        if (contentId.isBlank() || name.isBlank()) return null
        val singers = o.optJSONArray("singerList")
        val artist = if (singers != null && singers.length() > 0) {
            (0 until singers.length()).mapNotNull { singers.optJSONObject(it)?.optString("name") }
                .filter { it.isNotBlank() }.joinToString(" / ")
        } else o.optString("txt2")
        val cover = o.optString("img3").ifBlank { o.optString("img2") }
            .ifBlank { o.optString("img1") }.replace("http://", "https://")
        return NeteaseTrack(
            id = contentId.hashCode().toLong(), name = name, artists = artist,
            album = o.optString("album").ifBlank { o.optString("txt3") },
            coverUrl = cover, durationMs = o.optLong("duration") * 1000,
            source = "migu", extraId = "$contentId|$copyrightId|${o.optString("resourceType").ifBlank { "2" }}|${o.optString("lrcUrl")}"
        )
    }

    private fun tracksOf(arr: JSONArray?): List<NeteaseTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val songData = o.optString("songData")
            if (songData.isNotBlank()) {
                runCatching { trackOf(JSONObject(songData)) }.getOrNull() ?: trackOf(o)
            } else trackOf(o)
        }
    }

    fun search(keyword: String): List<NeteaseTrack> = runCatching {
        val text = httpGet(
            "https://app.u.nf.migu.cn/pc/resource/song/item/search/v1.0?text=${enc(keyword)}&pageNo=1&pageSize=20",
            headers()
        )
        tracksOf(JSONArray(text))
    }.getOrDefault(emptyList())

    fun playlistTracks(id: Long): List<NeteaseTrack> = runCatching {
        val out = mutableListOf<NeteaseTrack>()
        var page = 1
        while (page <= 10) {
            val root = getJson(
                "https://app.c.nf.migu.cn/MIGUM3.0/resource/playlist/song/v2.0?playlistId=$id&pageNo=$page&pageSize=100"
            )
            val data = root.optJSONObject("data") ?: break
            val pageTracks = tracksOf(data.optJSONArray("songList"))
            out.addAll(pageTracks)
            if (pageTracks.isEmpty() || out.size >= data.optInt("totalCount")) break
            page++
        }
        out.distinctBy { it.extraId }
    }.getOrDefault(emptyList())

    fun rankTracks(rankId: Long): List<NeteaseTrack> = runCatching {
        val root = getJson(
            "https://app.c.nf.migu.cn/pc/bmw/rank/rank-info/v1.0?rankId=$rankId&pageNo=1&pageSize=100"
        )
        tracksOf(root.optJSONObject("data")?.optJSONArray("contents"))
    }.getOrDefault(emptyList())

    fun albumTracks(albumId: String): List<NeteaseTrack> = runCatching {
        val root = getJson(
            "https://app.c.nf.migu.cn/MIGUM2.0/v1.0/content/queryAlbumSong?albumId=${enc(albumId)}&pageNo=1&pageSize=100"
        )
        tracksOf(root.optJSONObject("data")?.optJSONArray("songList"))
    }.getOrDefault(emptyList())

    fun artistTracks(artistId: String): List<NeteaseTrack> = runCatching {
        val root = getJson(
            "https://app.c.nf.migu.cn/bmw/singer/song/v1.0?singerId=${enc(artistId)}&pageNo=1&pageSize=100&type=1"
        )
        val data = root.optJSONObject("data") ?: JSONObject()
        tracksOf(data.optJSONArray("songList") ?: data.optJSONArray("contents") ?: data.optJSONArray("list"))
    }.getOrDefault(emptyList())

    private fun playlistsFromActions(arr: JSONArray?): List<NeteasePlaylist> {
        if (arr == null) return emptyList()
        val out = mutableListOf<NeteasePlaylist>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val action = o.optString("action")
            val id = Regex("""song-list-info\?id=(\d+)""").find(action)?.groupValues?.get(1)?.toLongOrNull()
                ?: o.optLong("id").takeIf { it > 0 } ?: continue
            val name = o.optString("txt").ifBlank { o.optString("title") }.ifBlank { o.optString("name") }
            if (name.isBlank()) continue
            out.add(
                NeteasePlaylist(
                    id = id, name = name,
                    coverUrl = o.optString("img").ifBlank { o.optString("pic") }
                        .ifBlank { o.optString("cover") }.replace("http://", "https://"),
                    trackCount = o.optInt("musicNum"), playCount = o.optLong("playNum"),
                    source = "migu", extraId = "playlist"
                )
            )
        }
        return out
    }

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val root = getJson(
                "https://app.c.nf.migu.cn/pc/bmw/page-data/playlist-square-recommend/v1.0?templateVersion=2"
            )
            val data = root.optJSONObject("data") ?: JSONObject()
            val groups = data.optJSONArray("groups") ?: data.optJSONArray("list") ?: JSONArray()
            for (i in 0 until groups.length()) {
                val group = groups.optJSONObject(i) ?: continue
                val title = group.optString("txt").ifBlank { group.optString("title") }
                    .ifBlank { "咪咕推荐歌单" }
                val playlists = playlistsFromActions(
                    group.optJSONArray("contents") ?: group.optJSONArray("list")
                        ?: group.optJSONArray("playlists")
                )
                if (playlists.isNotEmpty()) sections.add("咪咕$title" to playlists.distinctBy { it.id }.take(18))
            }
        }
        runCatching {
            val ranks = listOf(
                83048887L to "咪咕全网热歌榜", 83048867L to "咪咕免费热歌榜"
            ).map { (id, name) ->
                NeteasePlaylist(id, name, "", 0, 0, source = "migu", extraId = "rank")
            }
            sections.add("咪咕排行榜" to ranks)
        }
        return sections
    }

    fun playUrl(extraId: String): Pair<String?, String> {
        val parts = extraId.split("|")
        if (parts.size < 2) return null to "咪咕歌曲 ID 无效"
        val contentId = parts[0]
        val copyrightId = parts[1]
        val resourceType = parts.getOrNull(2)?.ifBlank { "2" } ?: "2"
        var lastError = "咪咕取链失败"
        for ((tone, label) in listOf("SQ" to "无损 FLAC", "HQ" to "极高 320k", "PQ" to "标准 128k")) {
            val root = getJson(
                "https://app.c.nf.migu.cn/MIGUM3.0/strategy/pc/listen/v1.0?resourceType=${enc(resourceType)}" +
                    "&copyrightId=${enc(copyrightId)}&contentId=${enc(contentId)}&toneFlag=$tone&netType=01"
            )
            val data = root.optJSONObject("data") ?: continue
            val url = data.optString("url")
            if (url.isNotBlank()) return url.replace("http://", "https://") to label
            lastError = when (data.optString("cannotCode")) {
                "440001" -> "咪咕该歌曲当前地区无法播放"
                "440013", "440022", "440014" -> "咪咕会员歌曲，登录有权益账号后可播放"
                else -> data.optJSONObject("dialogInfo")?.optString("text")
                    ?.ifBlank { null } ?: "咪咕取链失败"
            }
            if (data.optString("cannotCode") == "440001") break
        }
        return null to lastError
    }

    fun lyrics(extraId: String): List<Netease.LyricLine> = runCatching {
        val lrcUrl = extraId.split("|").getOrNull(3) ?: ""
        if (lrcUrl.isBlank()) return emptyList()
        Netease.parseLrcLines(httpGet(lrcUrl.replace("http://", "https://"), headers()))
    }.getOrDefault(emptyList())
}

object Qianqian {
    @Volatile var token: String = ""

    private fun request(path: String, params: LinkedHashMap<String, String>): JSONObject {
        val all = LinkedHashMap(params)
        all["appid"] = "16073360"
        all["timestamp"] = (System.currentTimeMillis() / 1000).toString()
        val sorted = all.entries.sortedBy { it.key }.joinToString("&") { "${it.key}=${it.value}" }
        all["sign"] = md5(sorted + "0b50b02fd0d73a9c4c8c3a781c30845f")
        val query = all.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        val headers = linkedMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36",
            "Referer" to "https://music.91q.com/player",
            "Accept-Encoding" to "gzip"
        )
        if (token.isNotBlank()) headers["Authorization"] = token
        return runCatching { JSONObject(httpGet("https://music.91q.com$path?$query", headers)) }
            .getOrDefault(JSONObject())
    }

    private fun dataOf(root: JSONObject): JSONObject = root.optJSONObject("data") ?: JSONObject()

    private fun trackOf(o: JSONObject): NeteaseTrack? {
        val tsid = o.optString("TSID").ifBlank { o.optString("assetId") }
        val name = o.optString("title")
        if (tsid.isBlank() || name.isBlank()) return null
        val artists = o.optJSONArray("artist")
        val artist = if (artists != null) {
            (0 until artists.length()).mapNotNull { artists.optJSONObject(it)?.optString("name") }
                .filter { it.isNotBlank() }.joinToString(" / ")
        } else ""
        return NeteaseTrack(
            id = tsid.hashCode().toLong(), name = name, artists = artist,
            album = o.optString("albumTitle"),
            coverUrl = o.optString("pic").replace("http://", "https://"),
            durationMs = o.optLong("duration") * 1000,
            source = "qianqian", extraId = tsid
        )
    }

    private fun tracksOf(arr: JSONArray?): List<NeteaseTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { trackOf(arr.optJSONObject(it) ?: JSONObject()) }
    }

    fun search(keyword: String): List<NeteaseTrack> = runCatching {
        val root = request(
            "/v1/search",
            linkedMapOf("word" to keyword, "type" to "1", "pageNo" to "1", "pageSize" to "50")
        )
        val data = dataOf(root)
        tracksOf(data.optJSONArray("result") ?: data.optJSONArray("list") ?: data.optJSONArray("typeTrack"))
    }.getOrDefault(emptyList())

    fun searchAlbums(keyword: String): List<Netease.SearchAlbum> = runCatching {
        val root = request(
            "/v1/search",
            linkedMapOf("word" to keyword, "type" to "3", "pageNo" to "1", "pageSize" to "30")
        )
        val data = dataOf(root)
        val arr = data.optJSONArray("result") ?: data.optJSONArray("list") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val code = o.optString("albumAssetCode").ifBlank { o.optString("assetCode") }
            if (code.isBlank()) null else Netease.SearchAlbum(
                id = code.hashCode().toLong(), name = o.optString("title"),
                artist = o.optJSONArray("artist")?.optJSONObject(0)?.optString("name") ?: "",
                coverUrl = o.optString("pic").replace("http://", "https://"),
                source = "qianqian", extraId = code
            )
        }
    }.getOrDefault(emptyList())

    fun searchArtists(keyword: String): List<Netease.SearchArtist> = runCatching {
        val root = request(
            "/v1/search",
            linkedMapOf("word" to keyword, "type" to "2", "pageNo" to "1", "pageSize" to "30")
        )
        val data = dataOf(root)
        val arr = data.optJSONArray("result") ?: data.optJSONArray("list") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val code = o.optString("artistCode")
            if (code.isBlank()) null else Netease.SearchArtist(
                id = code.hashCode().toLong(), name = o.optString("name"),
                avatarUrl = o.optString("pic").replace("http://", "https://"),
                albumCount = o.optInt("albumTotal"), musicCount = o.optInt("trackTotal"),
                source = "qianqian", extraId = code
            )
        }
    }.getOrDefault(emptyList())

    fun playlistTracks(id: Long): List<NeteaseTrack> = runCatching {
        val out = mutableListOf<NeteaseTrack>()
        var page = 1
        while (page <= 10) {
            val root = request(
                "/v1/tracklist/info",
                linkedMapOf(
                    "id" to id.toString(), "type" to "0",
                    "pageNo" to page.toString(), "pageSize" to "100"
                )
            )
            val data = dataOf(root)
            val pageTracks = tracksOf(data.optJSONArray("trackList"))
            out.addAll(pageTracks)
            if (pageTracks.isEmpty() || !data.optBoolean("haveMore")) break
            page++
        }
        out.distinctBy { it.extraId }
    }.getOrDefault(emptyList())

    fun albumTracks(code: String): List<NeteaseTrack> = runCatching {
        val root = request("/v1/album/info", linkedMapOf("albumAssetCode" to code))
        tracksOf(dataOf(root).optJSONArray("trackList"))
    }.getOrDefault(emptyList())

    fun artistTracks(code: String): List<NeteaseTrack> = runCatching {
        val root = request(
            "/v1/artist/song",
            linkedMapOf("artistCode" to code, "pageNo" to "1", "pageSize" to "100")
        )
        val data = dataOf(root)
        tracksOf(data.optJSONArray("result") ?: data.optJSONArray("list") ?: data.optJSONArray("trackList"))
    }.getOrDefault(emptyList())

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val root = request(
                "/v1/tracklist/list",
                linkedMapOf("pageNo" to "1", "pageSize" to "30")
            )
            val arr = dataOf(root).optJSONArray("result")
            val playlists = mutableListOf<NeteasePlaylist>()
            if (arr != null) for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optLong("id")
                if (id <= 0) continue
                playlists.add(
                    NeteasePlaylist(
                        id = id, name = o.optString("title"),
                        coverUrl = o.optString("pic").replace("http://", "https://"),
                        trackCount = o.optInt("trackCount"), playCount = o.optLong("playCount"),
                        source = "qianqian", extraId = "playlist"
                    )
                )
            }
            if (playlists.isNotEmpty()) sections.add("千千推荐歌单" to playlists.take(18))
        }
        return sections
    }

    fun playUrl(tsid: String): Pair<String?, String> {
        var lastError = "千千取链失败"
        for ((rate, label) in listOf("3000" to "无损 FLAC", "320" to "极高 320k", "128" to "标准 128k")) {
            val root = request(
                "/v1/song/tracklink",
                linkedMapOf("TSID" to tsid, "rate" to rate)
            )
            val data = dataOf(root)
            val path = data.optString("path")
            if (path.isNotBlank()) return path to label
            lastError = if (data.optInt("isVip") == 1) "千千会员歌曲，登录有权益账号后可播放"
            else "千千取链失败"
        }
        return null to lastError
    }

    fun lyrics(tsid: String): List<Netease.LyricLine> = runCatching {
        val root = request("/v1/song/info", linkedMapOf("TSID" to tsid))
        val arr = root.optJSONArray("data")
        val lyricUrl = arr?.optJSONObject(0)?.optString("lyric") ?: ""
        if (lyricUrl.isBlank() || !lyricUrl.contains(".lrc")) return emptyList()
        Netease.parseLrcLines(httpGet(lyricUrl.replace("http://", "https://")))
    }.getOrDefault(emptyList())
}

