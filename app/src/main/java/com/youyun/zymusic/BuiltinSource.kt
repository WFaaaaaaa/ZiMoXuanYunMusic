package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class BuiltinPlayResult(val url: String?, val error: String = "", val qualityLabel: String = "内置音源（主）")

object BuiltinSource {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Accept", "application/json")
        val code = conn.responseCode
        val body = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
        }.getOrDefault("")
        conn.disconnect()
        return if (code in 200..299) body else ""
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun norm(s: String): String = s.lowercase()
        .replace(Regex("[\\s\\-_/·・,，.。!！?？'\"“”‘’()（）\\[\\]【】]"), "")

    private fun gdUrl(source: String, id: String): BuiltinPlayResult? {
        if (id.isBlank()) return null
        for (br in listOf(999, 740, 320, 192, 128)) {
            val body = get("https://music-api.gdstudio.xyz/api.php?types=url&source=$source&id=${enc(id)}&br=$br")
            if (body.isBlank()) continue
            val json = runCatching { JSONObject(body) }.getOrNull() ?: continue
            val url = json.optString("url")
            if (url.startsWith("http")) {
                val realBr = json.optInt("br", br)
                val label = when {
                    realBr >= 740 -> "内置音源（主） · 无损"
                    realBr >= 320 -> "内置音源（主） · 320kbps"
                    realBr >= 192 -> "内置音源（主） · 192kbps"
                    realBr > 0 -> "内置音源（主） · ${realBr}kbps"
                    else -> "内置音源（主）"
                }
                return BuiltinPlayResult(url, qualityLabel = label)
            }
        }
        return null
    }

    private fun gdSearch(source: String, title: String, artist: String): String {
        val keyword = listOf(title, artist.substringBefore("/").substringBefore("、").trim())
            .filter { it.isNotBlank() }.joinToString(" ")
        if (keyword.isBlank()) return ""
        val body = get("https://music-api.gdstudio.xyz/api.php?types=search&source=$source&name=${enc(keyword)}&count=20&pages=1")
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return ""
        val wantTitle = norm(title)
        val wantArtist = norm(artist.substringBefore("/").substringBefore("、"))
        var fallback = ""
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = norm(o.optString("name").substringBefore("(").substringBefore("（"))
            val artists = o.optJSONArray("artist")
            val artistText = buildString {
                if (artists != null) for (j in 0 until artists.length()) append(artists.optString(j))
            }
            val id = o.optString("url_id").ifBlank { o.optString("id") }
            if (id.isBlank()) continue
            if (fallback.isBlank() && name == wantTitle) fallback = id
            if (name == wantTitle && (wantArtist.isBlank() || norm(artistText).contains(wantArtist) || wantArtist.contains(norm(artistText)))) return id
        }
        return fallback
    }

    private fun gdFetch(platform: String, songId: String, title: String, artist: String): BuiltinPlayResult? {
        if (platform == "netease" && songId.isNotBlank() && songId != "null") {
            gdUrl("netease", songId)?.let { return it }
        }
        if (title.isNotBlank()) {
            for (source in listOf("netease", "joox")) {
                val id = gdSearch(source, title, artist)
                if (id.isNotBlank()) gdUrl(source, id)?.let { return it }
            }
        }
        return null
    }

    private fun xfyunFetch(platform: String, songId: String): BuiltinPlayResult {
        if (platform != "netease" && platform != "qq") return BuiltinPlayResult(null, "内置音源（备）不支持该平台")
        if (songId.isBlank() || songId == "null") return BuiltinPlayResult(null, "内置音源（备）缺少歌曲 ID")
        val body = get("https://music.api.xfyun.club/api/v1/music/song?platform=" + enc(platform) + "&songId=" + enc(songId))
        if (body.isBlank()) return BuiltinPlayResult(null, "内置音源（备）请求失败")
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return BuiltinPlayResult(null, "内置音源（备）解析失败")
        if (json.optInt("code", -1) != 200) {
            val msg = json.optString("msg").ifBlank { json.optString("message") }
            return BuiltinPlayResult(null, "内置音源（备）解析失败" + if (msg.isBlank()) "" else "：$msg")
        }
        val src = json.optJSONObject("data")?.optString("src").orEmpty()
        if (src.isBlank() || src == "null") return BuiltinPlayResult(null, "内置音源（备）也没有这首歌的播放地址")
        return BuiltinPlayResult(src, qualityLabel = labelFor(platform, src))
    }

    fun fetchSongUrl(platform: String, songId: String, title: String = "", artist: String = ""): BuiltinPlayResult {
        val main = runCatching { gdFetch(platform, songId, title, artist) }.getOrNull()
        if (main != null) return main
        val backup = runCatching { xfyunFetch(platform, songId) }
            .getOrElse { BuiltinPlayResult(null, "内置音源（备）连接失败：${it.message ?: "网络异常"}") }
        if (!backup.url.isNullOrBlank()) return backup
        return BuiltinPlayResult(null, "内置音源（主）拿不到播放地址；" + backup.error.ifBlank { "内置音源（备）也拿不到" })
    }

    fun fetchLyrics(title: String, artist: String): List<Netease.LyricLine> {
        if (title.isBlank()) return emptyList()
        for (source in listOf("netease", "joox")) {
            val id = runCatching { gdSearch(source, title, artist) }.getOrDefault("")
            if (id.isBlank()) continue
            val body = get("https://music-api.gdstudio.xyz/api.php?types=lyric&source=$source&id=${enc(id)}")
            val lrc = runCatching { JSONObject(body).optString("lyric") }.getOrDefault("")
            if (lrc.isNotBlank()) {
                val lines = Platforms.parseLrc(lrc)
                if (lines.isNotEmpty()) return lines
            }
        }
        return emptyList()
    }

    private fun labelFor(platform: String, src: String): String {
        if (platform == "qq") {
            return when {
                src.contains("/F000") -> "内置音源（备） · 无损"
                src.contains("/M800") -> "内置音源（备） · 320kbps"
                src.contains("/M500") -> "内置音源（备） · 128kbps"
                src.contains("/C400") -> "内置音源（备） · 96kbps"
                else -> "内置音源（备）"
            }
        }
        return "内置音源（备）"
    }
}
