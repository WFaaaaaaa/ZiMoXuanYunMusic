package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

object Bilibili {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
    const val REFERER = "https://www.bilibili.com/"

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
        if (buvidCookie.isNotBlank()) conn.setRequestProperty("Cookie", buvidCookie)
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

    private fun resolveLink(text: String): Pair<String, Int>? {
        extractBvid(text)?.let { bvid ->
            val p = Regex("""[?&]p=(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            return bvid to p
        }
        val url = Regex("""https?://[^\s，。；;]+""").find(text)?.value ?: return null
        var current = url
        repeat(5) {
            extractBvid(current)?.let { return it to 0 }
            val conn = open(current, follow = false)
            val location = conn.getHeaderField("Location").orEmpty()
            runCatching { conn.disconnect() }
            if (location.isBlank()) return null
            current = if (location.startsWith("http")) location else URL(URL(current), location).toString()
        }
        return extractBvid(current)?.let { it to 0 }
    }

    fun fetchTracks(link: String): List<NeteaseTrack> {
        val (bvid, page) = resolveLink(link) ?: return emptyList()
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
        val chosen = if (page in 1..parts.size) listOf(parts[page - 1]) else parts
        return chosen.map { (cid, part, durationMs) ->
            NeteaseTrack(
                id = 0L,
                name = if (chosen.size > 1 && part.isNotBlank()) "$title · $part" else title,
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

    fun playUrl(extraId: String): Pair<String?, String> {
        val bvid = extraId.substringBefore("|")
        val cid = extraId.substringAfter("|", "")
        if (bvid.isBlank() || cid.isBlank()) return null to "哔哩哔哩缺少视频标识"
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
        val bvid = extraId.substringBefore("|")
        val cid = extraId.substringAfter("|", "")
        if (bvid.isBlank() || cid.isBlank()) return emptyList()
        val root = runCatching {
            getJson("https://api.bilibili.com/x/player/v2?bvid=$bvid&cid=$cid")
        }.getOrNull() ?: return emptyList()
        val subtitles = root.optJSONObject("data")?.optJSONObject("subtitle")
            ?.optJSONArray("subtitles") ?: return emptyList()
        if (subtitles.length() == 0) return emptyList()
        var chosen: JSONObject? = null
        for (i in 0 until subtitles.length()) {
            val item = subtitles.optJSONObject(i) ?: continue
            val lan = item.optString("lan")
            if (lan.startsWith("zh") || lan.contains("ai")) {
                chosen = item
                if (lan == "zh-CN" || lan == "ai-zh") break
            }
        }
        val sub = chosen ?: subtitles.optJSONObject(0) ?: return emptyList()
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
}
