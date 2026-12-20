package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Douyin {
    const val UA = "Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1"

    fun isDouyinLink(text: String): Boolean {
        if (text.contains("music.douyin.com") || text.contains("qishui")) return false
        return text.contains("douyin.com")
    }

    private fun open(url: String, follow: Boolean = true): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.instanceFollowRedirects = follow
        conn.setRequestProperty("User-Agent", UA)
        return conn
    }

    private fun idIn(text: String): String? =
        Regex("""douyin\.com/(?:share/)?(?:video|note)/(\d+)""").find(text)?.groupValues?.get(1)
            ?: Regex("""[?&](?:modal_id|aweme_id)=(\d+)""").find(text)?.groupValues?.get(1)

    fun extractAwemeId(text: String): String? {
        idIn(text)?.let { return it }
        var current = Regex("""https?://[^\s，。；、）)】"']+""").find(text)?.value
            ?.trimEnd('.', ',', ';') ?: return null
        repeat(6) {
            val next = runCatching {
                val conn = open(current, follow = false)
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !location.isNullOrBlank()) {
                    if (location.startsWith("http")) location
                    else URL(URL(current), location).toString()
                } else null
            }.getOrNull() ?: return idIn(current)
            idIn(next)?.let { return it }
            if (next == current) return null
            current = next
        }
        return idIn(current)
    }

    private fun detail(awemeId: String): JSONObject? = runCatching {
        val url = "https://api.amemv.com/aweme/v1/aweme/detail/?aweme_id=$awemeId" +
            "&aid=6383&device_platform=web&version_code=190500"
        val conn = open(url)
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (body.isBlank()) return@runCatching null
        JSONObject(body).optJSONObject("aweme_detail")
    }.getOrNull()

    private fun firstUrl(obj: JSONObject?): String {
        val list = obj?.optJSONArray("url_list") ?: return ""
        for (i in 0 until list.length()) {
            val url = list.optString(i)
            if (url.startsWith("http")) return url
        }
        return ""
    }

    private fun audioOf(detail: JSONObject): Pair<String, String> {
        val musicUrl = firstUrl(detail.optJSONObject("music")?.optJSONObject("play_url"))
        if (musicUrl.isNotBlank()) return musicUrl to "抖音"
        val videoUrl = firstUrl(detail.optJSONObject("video")?.optJSONObject("play_addr"))
        if (videoUrl.isNotBlank()) return videoUrl to "抖音 · 视频音轨"
        return "" to ""
    }

    fun fetchTracks(text: String): List<NeteaseTrack> {
        val awemeId = extractAwemeId(text) ?: return emptyList()
        val detail = detail(awemeId) ?: return emptyList()
        if (audioOf(detail).first.isBlank()) return emptyList()
        val music = detail.optJSONObject("music")
        val video = detail.optJSONObject("video")
        val authorName = detail.optJSONObject("author")?.optString("nickname").orEmpty()
        val musicTitle = music?.optString("title").orEmpty()
        val originalSound = music?.optBoolean("is_original_sound") == true ||
            Regex("""^@.+创作的原声$""").matches(musicTitle)
        val desc = detail.optString("desc").replace(Regex("""\s+"""), " ").trim()
        val videoMs = detail.optLong("duration").takeIf { it > 0 }
            ?: video?.optLong("duration") ?: 0L
        val musicMs = (music?.optLong("duration") ?: 0L) * 1000
        val durationMs = when {
            musicMs <= 0 -> videoMs
            videoMs > 0 && kotlin.math.abs(musicMs - videoMs) <= 2000 -> videoMs
            else -> musicMs
        }
        val cover = firstUrl(video?.optJSONObject("origin_cover"))
            .ifBlank { firstUrl(video?.optJSONObject("cover")) }
            .ifBlank { firstUrl(music?.optJSONObject("cover_large")) }
            .ifBlank { firstUrl(music?.optJSONObject("cover_medium")) }
        val name: String
        val artists: String
        val album: String
        if (!originalSound && musicTitle.isNotBlank()) {
            name = musicTitle
            artists = music?.optString("author").orEmpty().ifBlank { authorName }
            album = music?.optString("album").orEmpty().ifBlank { "抖音" }
        } else {
            name = desc.ifBlank { musicTitle }.ifBlank { "抖音视频" }
            artists = authorName
            album = "抖音"
        }
        return listOf(
            NeteaseTrack(
                id = awemeId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = name,
                artists = artists,
                album = album,
                coverUrl = cover,
                durationMs = durationMs,
                source = "douyin",
                extraId = awemeId
            )
        )
    }

    fun resolvePlayUrl(awemeId: String): Pair<String?, String> {
        val id = awemeId.trim()
        if (id.isBlank()) return null to "抖音缺少视频标识"
        val detail = detail(id) ?: return null to "抖音视频不存在或已下架"
        val (url, label) = audioOf(detail)
        if (url.isBlank()) return null to "抖音拿不到音频地址"
        return url to label
    }

    fun playUrl(awemeId: String): Pair<String?, String> = resolvePlayUrl(awemeId)
}
