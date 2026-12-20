package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

data class BuiltinPlayResult(
    val url: String?,
    val error: String = "",
    val qualityLabel: String = "内置音源（主）",
    val kind: String = "",
    val gdSource: String = "",
    val gdId: String = "",
    val br: Int = 0,
    val rateLimited: Boolean = false
)

object BuiltinSource {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private val searchCache = ConcurrentHashMap<String, String>()
    private val pool = Executors.newFixedThreadPool(4) { r -> Thread(r, "gd-source").apply { isDaemon = true } }
    @Volatile private var rateLimitedUntil = 0L

    fun clearCaches() {
        searchCache.clear()
    }

    private data class HttpResult(val code: Int, val body: String)

    private fun get(url: String): HttpResult {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 8000
        conn.readTimeout = 10000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Accept", "application/json")
        val code = conn.responseCode
        val body = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
        }.getOrDefault("")
        conn.disconnect()
        return HttpResult(code, body)
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private val tradToSimp = mapOf(
        '週' to '周', '傑' to '杰', '倫' to '伦', '陳' to '陈', '劉' to '刘', '張' to '张', '楊' to '杨',
        '黃' to '黄', '吳' to '吴', '鄭' to '郑', '謝' to '谢', '韓' to '韩', '鄧' to '邓', '馮' to '冯',
        '於' to '于', '蕭' to '萧', '蘇' to '苏', '盧' to '卢', '蔣' to '蒋', '蔡' to '蔡', '賈' to '贾',
        '葉' to '叶', '閻' to '阎', '餘' to '余', '潘' to '潘', '杜' to '杜', '戴' to '戴', '夏' to '夏',
        '鍾' to '钟', '汪' to '汪', '田' to '田', '任' to '任', '姜' to '姜', '範' to '范', '方' to '方',
        '石' to '石', '姚' to '姚', '譚' to '谭', '廖' to '廖', '鄒' to '邹', '熊' to '熊', '金' to '金',
        '陸' to '陆', '郝' to '郝', '孔' to '孔', '白' to '白', '崔' to '崔', '康' to '康', '毛' to '毛',
        '邱' to '邱', '秦' to '秦', '江' to '江', '史' to '史', '顧' to '顾', '侯' to '侯', '邵' to '邵',
        '孟' to '孟', '龍' to '龙', '萬' to '万', '段' to '段', '雷' to '雷', '錢' to '钱', '湯' to '汤',
        '尹' to '尹', '黎' to '黎', '易' to '易', '常' to '常', '武' to '武', '莫' to '莫', '賀' to '贺',
        '賴' to '赖', '龔' to '龚', '文' to '文', '愛' to '爱', '國' to '国', '樂' to '乐', '夢' to '梦',
        '風' to '风', '雲' to '云', '飛' to '飞', '鳥' to '鸟', '魚' to '鱼', '馬' to '马', '龍' to '龙',
        '鳳' to '凤', '陽' to '阳', '陰' to '阴', '時' to '时', '間' to '间', '裡' to '里', '這' to '这',
        '個' to '个', '們' to '们', '為' to '为', '麼' to '么', '還' to '还', '過' to '过', '來' to '来',
        '說' to '说', '話' to '话', '聽' to '听', '見' to '见', '觀' to '观', '歡' to '欢', '慶' to '庆',
        '聲' to '声', '響' to '响', '號' to '号', '專' to '专', '輯' to '辑', '錄' to '录', '製' to '制',
        '藝' to '艺', '術' to '术', '華' to '华', '語' to '语', '詞' to '词', '詩' to '诗', '書' to '书',
        '畫' to '画', '寫' to '写', '讀' to '读', '謝' to '谢', '請' to '请', '讓' to '让', '給' to '给',
        '與' to '与', '對' to '对', '從' to '从', '後' to '后', '前' to '前', '開' to '开', '關' to '关',
        '門' to '门', '車' to '车', '長' to '长', '東' to '东', '西' to '西', '南' to '南', '北' to '北',
        '歡' to '欢', '麗' to '丽', '美' to '美', '麗' to '丽', '靜' to '静', '遠' to '远', '近' to '近',
        '邊' to '边', '裡' to '里', '外' to '外', '內' to '内', '間' to '间', '點' to '点', '線' to '线',
        '紅' to '红', '綠' to '绿', '藍' to '蓝', '黃' to '黄', '黑' to '黑', '白' to '白', '銀' to '银',
        '鐵' to '铁', '鋼' to '钢', '銅' to '铜', '錫' to '锡', '鉛' to '铅', '鋁' to '铝', '鋅' to '锌'
    )

    private fun norm(s: String): String = s.lowercase()
        .map { tradToSimp[it] ?: it }.joinToString("")
        .replace(Regex("[\\s\\-_/·・,，.。!！?？'\"“”‘’()（）\\[\\]【】]"), "")

    private fun isRateLimited(r: HttpResult): Boolean =
        r.code == 429 || r.body.contains("too many", true) || r.body.contains("rate limit", true) ||
            r.body.contains("频繁") || r.body.contains("限流")

    private fun gdUrl(source: String, id: String, br: Int): BuiltinPlayResult? {
        if (id.isBlank()) return null
        if (System.currentTimeMillis() < rateLimitedUntil) {
            return BuiltinPlayResult(null, "内置音源（主）请求频繁，已被限流", kind = "gd", rateLimited = true)
        }
        val r = get("https://music-api.gdstudio.xyz/api.php?types=url&source=$source&id=${enc(id)}&br=$br")
        if (isRateLimited(r)) {
            rateLimitedUntil = System.currentTimeMillis() + 60_000
            return BuiltinPlayResult(null, "内置音源（主）请求频繁，已被限流（HTTP ${r.code}）", kind = "gd", rateLimited = true)
        }
        if (r.code !in 200..299 || r.body.isBlank()) {
            return BuiltinPlayResult(null, "内置音源（主）请求失败（HTTP ${r.code}）", kind = "gd")
        }
        val json = runCatching { JSONObject(r.body) }.getOrNull()
            ?: return BuiltinPlayResult(null, "内置音源（主）解析失败", kind = "gd")
        val url = json.optString("url")
        if (!url.startsWith("http")) return null
        val realBr = json.optInt("br", br)
        val label = when {
            realBr >= 740 -> "内置音源（主） · 无损"
            realBr >= 320 -> "内置音源（主） · 320kbps"
            realBr >= 192 -> "内置音源（主） · 192kbps"
            realBr > 0 -> "内置音源（主） · ${realBr}kbps"
            else -> "内置音源（主）"
        }
        return BuiltinPlayResult(url, qualityLabel = label, kind = "gd", gdSource = source, gdId = id, br = br)
    }

    private fun gdSearch(source: String, title: String, artist: String, album: String): String {
        val firstArtist = artist.substringBefore("/").substringBefore("、").substringBefore(",").trim()
        val keyword = listOf(title, firstArtist).filter { it.isNotBlank() }.joinToString(" ")
        if (keyword.isBlank()) return ""
        val cacheKey = "$source|${norm(title)}|${norm(firstArtist)}|${norm(album)}"
        searchCache[cacheKey]?.let { return it }
        if (System.currentTimeMillis() < rateLimitedUntil) return ""
        val r = get("https://music-api.gdstudio.xyz/api.php?types=search&source=$source&name=${enc(keyword)}&count=20&pages=1")
        if (isRateLimited(r)) {
            rateLimitedUntil = System.currentTimeMillis() + 60_000
            return ""
        }
        if (r.code !in 200..299) return ""
        val arr = runCatching { JSONArray(r.body) }.getOrNull() ?: return ""
        val wantTitle = norm(title.substringBefore("(").substringBefore("（"))
        val wantArtist = norm(firstArtist)
        val wantAlbum = norm(album)
        var bestId = ""
        var bestScore = -1
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = norm(o.optString("name").substringBefore("(").substringBefore("（"))
            if (name != wantTitle) continue
            val artists = o.optJSONArray("artist")
            val artistNames = mutableListOf<String>()
            if (artists != null) for (j in 0 until artists.length()) artistNames.add(norm(artists.optString(j)))
            if (wantArtist.isNotBlank() && artistNames.none { it == wantArtist || it.contains(wantArtist) || wantArtist.contains(it) }) continue
            val id = o.optString("url_id").ifBlank { o.optString("id") }
            if (id.isBlank()) continue
            var score = 10
            if (artistNames.any { it == wantArtist }) score += 10
            val albumText = norm(o.optString("album"))
            if (wantAlbum.isNotBlank() && albumText.isNotBlank()) {
                if (albumText == wantAlbum) score += 10 else if (albumText.contains(wantAlbum) || wantAlbum.contains(albumText)) score += 5 else score -= 3
            }
            if (score > bestScore) { bestScore = score; bestId = id }
        }
        if (bestId.isNotBlank()) searchCache[cacheKey] = bestId
        return bestId
    }

    fun fetchGd(platform: String, songId: String, title: String, artist: String, album: String = "", br: Int = 320): BuiltinPlayResult {
        var lastError = ""
        if (platform == "netease" && songId.isNotBlank() && songId != "null") {
            val direct = runCatching { gdUrl("netease", songId, br) }.getOrNull()
            if (!direct?.url.isNullOrBlank()) return direct!!
            if (direct?.rateLimited == true) return direct
            if (!direct?.error.isNullOrBlank()) lastError = direct!!.error
        }
        if (title.isBlank()) return BuiltinPlayResult(null, lastError.ifBlank { "内置音源（主）拿不到播放地址" }, kind = "gd")
        val futures = listOf("netease", "joox").map { source ->
            source to pool.submit(Callable { runCatching { gdSearch(source, title, artist, album) }.getOrDefault("") })
        }
        val ids = futures.map { (source, f) -> source to runCatching { f.get() }.getOrDefault("") }
            .filter { it.second.isNotBlank() }
        if (ids.isEmpty()) {
            val limited = System.currentTimeMillis() < rateLimitedUntil
            return BuiltinPlayResult(
                null,
                if (limited) "内置音源（主）请求频繁，已被限流" else lastError.ifBlank { "内置音源（主）没有匹配到原唱版本" },
                kind = "gd", rateLimited = limited
            )
        }
        val urlFutures = ids.map { (source, id) ->
            pool.submit(Callable { runCatching { gdUrl(source, id, br) }.getOrNull() })
        }
        for (f in urlFutures) {
            val result = runCatching { f.get() }.getOrNull() ?: continue
            if (!result.url.isNullOrBlank()) return result
            if (result.rateLimited) return result
            if (result.error.isNotBlank()) lastError = result.error
        }
        return BuiltinPlayResult(null, lastError.ifBlank { "内置音源（主）拿不到播放地址" }, kind = "gd")
    }

    fun fetchBaiji(platform: String, songId: String, title: String = "", artist: String = "", br: Int = 320): BuiltinPlayResult {
        val rid = if (platform == "kuwo") songId.removePrefix("MUSIC_").filter { it.isDigit() } else {
            if (title.isBlank()) return BuiltinPlayResult(null, "内置音源（白姬）缺少歌名", kind = "baiji")
            val firstArtist = artist.substringBefore("/").substringBefore("、").substringBefore(",").trim()
            val wantTitle = norm(title.substringBefore("(").substringBefore("（"))
            val wantArtist = norm(firstArtist)
            Platforms.kuwoSearch(listOf(title, firstArtist).filter { it.isNotBlank() }.joinToString(" "))
                .firstOrNull { track ->
                    norm(track.name.substringBefore("(").substringBefore("（")) == wantTitle &&
                        (wantArtist.isBlank() || norm(track.artists).let { it.contains(wantArtist) || wantArtist.contains(it) })
                }?.extraId?.filter { it.isDigit() }.orEmpty()
        }
        if (rid.isBlank() || rid == "0") return BuiltinPlayResult(null, "内置音源（白姬）没有匹配到酷我版本", kind = "baiji")
        val chain = when {
            br >= 740 -> listOf("2000kflac" to "无损", "320kmp3" to "320kbps", "128kmp3" to "128kbps")
            br >= 320 -> listOf("320kmp3" to "320kbps", "128kmp3" to "128kbps")
            else -> listOf("128kmp3" to "128kbps")
        }
        var lastError = ""
        for ((brText, label) in chain) {
            val r = get(
                "https://nmobi.kuwo.cn/mobi.s?f=web&user=0&source=kwplayerhd_ar_6.6.6.6_tianbao_T1A_qirui.apk" +
                    "&type=convert_url_with_sign&rid=$rid&br=$brText"
            )
            if (r.code !in 200..299) { lastError = "内置音源（白姬）请求失败（HTTP ${r.code}）"; continue }
            val json = runCatching { JSONObject(r.body) }.getOrNull()
            if (json == null) { lastError = "内置音源（白姬）解析失败"; continue }
            if (json.optInt("code", -1) != 200) { lastError = "内置音源（白姬）未返回歌曲信息（${json.optInt("code")}）"; continue }
            val data = json.optJSONObject("data")
            if (data == null) { lastError = "内置音源（白姬）未返回歌曲信息"; continue }
            if (data.optString("ekey").isNotBlank()) { lastError = "内置音源（白姬）不支持加密音频"; continue }
            if (data.optInt("bitrate") == 1 && data.optInt("duration") == 11) { lastError = "内置音源（白姬）只返回了占位音频"; continue }
            val url = data.optString("url").trim().replaceFirst("http://", "https://")
            if (!url.startsWith("https://") || !url.contains(".kuwo.cn/")) { lastError = "内置音源（白姬）未返回可用地址"; continue }
            return BuiltinPlayResult(url, qualityLabel = "内置音源（白姬） · $label", kind = "baiji")
        }
        return BuiltinPlayResult(null, lastError.ifBlank { "内置音源（白姬）拿不到播放地址" }, kind = "baiji")
    }

    fun fetchBackup(platform: String, songId: String): BuiltinPlayResult {
        val result = runCatching { xfyunFetch(platform, songId) }
            .getOrElse { BuiltinPlayResult(null, "内置音源（备）连接失败：${it.message ?: "网络异常"}", kind = "backup") }
        return result.copy(kind = "backup")
    }

    private fun xfyunFetch(platform: String, songId: String): BuiltinPlayResult {
        if (platform != "netease" && platform != "qq") return BuiltinPlayResult(null, "内置音源（备）不支持该平台", kind = "backup")
        if (songId.isBlank() || songId == "null") return BuiltinPlayResult(null, "内置音源（备）缺少歌曲 ID", kind = "backup")
        val r = get("https://music.api.xfyun.club/api/v1/music/song?platform=" + enc(platform) + "&songId=" + enc(songId))
        if (r.code !in 200..299 || r.body.isBlank()) return BuiltinPlayResult(null, "内置音源（备）请求失败（HTTP ${r.code}）", kind = "backup")
        val json = runCatching { JSONObject(r.body) }.getOrNull() ?: return BuiltinPlayResult(null, "内置音源（备）解析失败", kind = "backup")
        if (json.optInt("code", -1) != 200) {
            val msg = json.optString("msg").ifBlank { json.optString("message") }
            return BuiltinPlayResult(null, "内置音源（备）解析失败" + if (msg.isBlank()) "" else "：$msg", kind = "backup")
        }
        val src = json.optJSONObject("data")?.optString("src").orEmpty()
        if (src.isBlank() || src == "null") return BuiltinPlayResult(null, "内置音源（备）也没有这首歌的播放地址", kind = "backup")
        return BuiltinPlayResult(src, qualityLabel = labelFor(platform, src), kind = "backup")
    }

    fun fetchSongUrl(
        platform: String, songId: String, title: String = "", artist: String = "",
        album: String = "", br: Int = 320
    ): BuiltinPlayResult {
        val main = runCatching { fetchGd(platform, songId, title, artist, album, br) }
            .getOrElse { BuiltinPlayResult(null, "内置音源（主）连接失败：${it.message ?: "网络异常"}", kind = "gd") }
        if (!main.url.isNullOrBlank()) return main
        val baiji = runCatching { fetchBaiji(platform, songId, title, artist, br) }
            .getOrElse { BuiltinPlayResult(null, "内置音源（白姬）连接失败：${it.message ?: "网络异常"}", kind = "baiji") }
        if (!baiji.url.isNullOrBlank()) return if (main.rateLimited) baiji.copy(error = main.error, rateLimited = true) else baiji
        val backup = fetchBackup(platform, songId)
        if (!backup.url.isNullOrBlank()) {
            return if (main.rateLimited) backup.copy(error = main.error, rateLimited = true) else backup
        }
        return BuiltinPlayResult(
            null,
            main.error.ifBlank { "内置音源（主）拿不到播放地址" } + "；" + baiji.error.ifBlank { "内置音源（白姬）也拿不到" } + "；" + backup.error.ifBlank { "内置音源（备）也拿不到" },
            kind = "backup", rateLimited = main.rateLimited
        )
    }

    fun fetchLyrics(title: String, artist: String): List<Netease.LyricLine> {
        if (title.isBlank()) return emptyList()
        val futures = listOf("netease", "joox").map { source ->
            source to pool.submit(Callable { runCatching { gdSearch(source, title, artist, "") }.getOrDefault("") })
        }
        for ((source, f) in futures) {
            val id = runCatching { f.get() }.getOrDefault("")
            if (id.isBlank()) continue
            val r = get("https://music-api.gdstudio.xyz/api.php?types=lyric&source=$source&id=${enc(id)}")
            if (r.code !in 200..299) continue
            val lrc = runCatching { JSONObject(r.body).optString("lyric") }.getOrDefault("")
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
