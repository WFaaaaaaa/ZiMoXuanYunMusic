package com.youyun.zymusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.nio.ByteBuffer
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

private fun httpRequest(
    url: String,
    method: String = "GET",
    body: String? = null,
    headers: Map<String, String> = emptyMap()
): Pair<Int, String> {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 12000
    conn.readTimeout = 20000
    conn.requestMethod = method
    conn.instanceFollowRedirects = true
    headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
    if (body != null) {
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
    }
    val code = conn.responseCode
    val text = runCatching {
        (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }.getOrDefault("")
    conn.disconnect()
    return code to text
}

private fun JSONObject.obj(key: String): JSONObject? = optJSONObject(key)
private fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()
private fun JSONArray.objects(): List<JSONObject> =
    (0 until length()).mapNotNull { optJSONObject(it) }
private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

object AppleMusic {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private var cachedToken: String = ""
    private var tokenExpiry: Long = 0L

    fun storefront(context: Context): String =
        context.getSharedPreferences("apple_music", Context.MODE_PRIVATE)
            .getString("storefront", null)?.takeIf { it.isNotBlank() } ?: "cn"

    fun saveStorefront(context: Context, value: String) {
        if (value.isNotBlank()) {
            context.getSharedPreferences("apple_music", Context.MODE_PRIVATE)
                .edit().putString("storefront", value.lowercase()).apply()
        }
    }

    fun mediaUserToken(): String? =
        CookieManager.getInstance().getCookie("https://music.apple.com")
            ?.split(';')?.map { it.trim() }
            ?.firstOrNull { it.startsWith("media-user-token=") }
            ?.substringAfter('=')?.takeIf { it.isNotBlank() }

    fun loggedIn(): Boolean = mediaUserToken() != null

    fun logout() {
        val cm = CookieManager.getInstance()
        listOf("https://music.apple.com", "https://apple.com", "https://idmsa.apple.com").forEach { url ->
            cm.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }
                ?.filter { it.isNotEmpty() }?.forEach { name ->
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/")
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=.apple.com")
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=.music.apple.com")
                }
        }
        cm.flush()
    }

    @Synchronized
    private fun developerToken(forceRefresh: Boolean = false): String {
        if (!forceRefresh && cachedToken.isNotBlank() &&
            tokenExpiry > System.currentTimeMillis() + 86_400_000L
        ) return cachedToken
        val page = httpRequest("https://music.apple.com/us/new", headers = mapOf("User-Agent" to UA)).second
        val scripts = Regex("""/assets/[^"']+\.js""").findAll(page).map { it.value }.distinct()
            .sortedByDescending { it.contains("index") }.toList()
        for (path in scripts) {
            val js = httpRequest("https://music.apple.com$path", headers = mapOf("User-Agent" to UA)).second
            val token = Regex("""["'](eyJ[A-Za-z0-9_=-]+\.[A-Za-z0-9_=-]+\.[A-Za-z0-9_=-]+)["']""")
                .find(js)?.groupValues?.get(1) ?: continue
            cachedToken = token
            tokenExpiry = runCatching {
                val payload = token.split('.')[1]
                val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
                JSONObject(String(Base64.decode(padded, Base64.URL_SAFE), Charsets.UTF_8))
                    .optLong("exp") * 1000L
            }.getOrDefault(System.currentTimeMillis() + 30L * 86_400_000L)
            return token
        }
        throw IOException("Apple Music 访问令牌获取失败")
    }

    private fun get(url: String, userToken: Boolean = false, retried: Boolean = false): JSONObject {
        val headers = mutableMapOf(
            "Authorization" to "Bearer ${developerToken(retried)}",
            "Origin" to "https://music.apple.com",
            "User-Agent" to UA
        )
        if (userToken) {
            headers["Media-User-Token"] = mediaUserToken()
                ?: throw IOException("请先在设置-音源登录 Apple Music")
        }
        val (code, body) = httpRequest(url, headers = headers)
        if ((code == 401 || code == 403) && !retried) return get(url, userToken, retried = true)
        if (code !in 200..299) throw IOException("Apple Music 请求失败（$code）")
        return JSONObject(body)
    }

    private fun catalog(context: Context, path: String): JSONObject =
        get("https://amp-api.music.apple.com/v1/catalog/${storefront(context)}/$path")

    private fun artwork(attrs: JSONObject): String {
        val art = attrs.obj("artwork") ?: return ""
        return art.optString("url").replace("{w}", "600").replace("{h}", "600")
    }

    private fun song(row: JSONObject): NeteaseTrack? {
        val catalogRow = row.obj("relationships")?.obj("catalog")?.arr("data")?.objects()
            ?.firstOrNull { it.obj("attributes") != null } ?: row
        val attrs = catalogRow.obj("attributes") ?: return null
        val id = attrs.obj("playParams")?.optString("catalogId")?.takeIf { it.isNotBlank() }
            ?: catalogRow.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = attrs.optString("name").takeIf { it.isNotBlank() } ?: return null
        return NeteaseTrack(
            id = id.toLongOrNull() ?: 0L,
            name = name,
            artists = attrs.optString("artistName"),
            album = attrs.optString("albumName"),
            coverUrl = artwork(attrs),
            durationMs = attrs.optLong("durationInMillis"),
            source = "apple",
            extraId = id
        )
    }

    private fun searchResults(context: Context, query: String, types: String): JSONObject =
        catalog(context, "search?term=${enc(query)}&types=$types&limit=25").obj("results") ?: JSONObject()

    fun searchSongs(context: Context, query: String): List<NeteaseTrack> =
        searchResults(context, query, "songs").obj("songs")?.arr("data")?.objects()
            ?.mapNotNull { song(it) }.orEmpty()

    fun searchAlbums(context: Context, query: String): List<Netease.SearchAlbum> =
        searchResults(context, query, "albums").obj("albums")?.arr("data")?.objects()?.mapNotNull { row ->
            val attrs = row.obj("attributes") ?: return@mapNotNull null
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Netease.SearchAlbum(
                id = id.toLongOrNull() ?: 0L,
                name = attrs.optString("name"),
                artist = attrs.optString("artistName"),
                coverUrl = artwork(attrs),
                source = "apple",
                extraId = id
            )
        }.orEmpty()

    fun searchArtists(context: Context, query: String): List<Netease.SearchArtist> =
        searchResults(context, query, "artists").obj("artists")?.arr("data")?.objects()?.mapNotNull { row ->
            val attrs = row.obj("attributes") ?: return@mapNotNull null
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Netease.SearchArtist(
                id = id.toLongOrNull() ?: 0L,
                name = attrs.optString("name"),
                avatarUrl = artwork(attrs),
                albumCount = 0,
                musicCount = 0,
                source = "apple",
                extraId = id
            )
        }.orEmpty()

    fun searchPlaylists(context: Context, query: String): List<NeteasePlaylist> =
        searchResults(context, query, "playlists").obj("playlists")?.arr("data")?.objects()?.mapNotNull { row ->
            val attrs = row.obj("attributes") ?: return@mapNotNull null
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NeteasePlaylist(
                id = id.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = attrs.optString("name"),
                coverUrl = artwork(attrs),
                trackCount = 0,
                playCount = 0,
                source = "apple",
                extraId = "catalog:$id"
            )
        }.orEmpty()

    private fun pagedTracks(context: Context, firstPath: String, userToken: Boolean): List<NeteaseTrack> {
        val out = mutableListOf<NeteaseTrack>()
        var next: String? = firstPath
        var pages = 0
        while (next != null && pages < 100) {
            val root = get("https://amp-api.music.apple.com$next", userToken = userToken)
            root.arr("data").objects().mapNotNullTo(out) { song(it) }
            next = root.optString("next").takeIf { it.isNotBlank() }
            pages++
        }
        return out
    }

    fun dynamicCoverUrl(context: Context, title: String, artist: String, album: String): String? {
if (title.isBlank() || artist.isBlank()) return null
fun norm(v: String): String {
val decomposed = java.text.Normalizer.normalize(v, java.text.Normalizer.Form.NFKD)
return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase()
.replace("&", "and").replace(Regex("[^\\p{L}\\p{N}]"), "")
}
fun coreTitle(v: String): String {
var s = v
s = s.replace(Regex("[\\u0028\\uFF08\\u005B\\u3010][^\\u0029\\uFF09\\u005D\\u3011]*(?i:feat\\.?|ft\\.?|featuring|with|prod\\.?|explicit|clean|remaster(?:ed)?|single|ep|version|mono|stereo|bonus)[^\\u0029\\uFF09\\u005D\\u3011]*[\\u0029\\uFF09\\u005D\\u3011]"), " ")
s = s.replace(Regex("(?i)\\s[-–—]\\s*(remaster(?:ed)?|single|ep|explicit|clean|mono|stereo|.*version).*$"), " ")
s = s.replace(Regex("(?i)\\b(feat\\.|ft\\.|featuring)\\b.*$"), " ")
return norm(s)
}
val aliases = mapOf(
"周杰伦" to listOf("jaychou"), "林俊杰" to listOf("jjlin"), "陈奕迅" to listOf("easonchan"),
"邓紫棋" to listOf("gem", "gemtang"), "蔡依林" to listOf("jolintsai"), "五月天" to listOf("mayday"),
"薛之谦" to listOf("jokerxue"), "李荣浩" to listOf("ronghaoli"), "周深" to listOf("zhoushen", "charliezhou"),
"毛不易" to listOf("maobuyi"), "华晨宇" to listOf("huachenyu"), "张杰" to listOf("jasonzhang"),
"汪苏泷" to listOf("silencewang"), "徐佳莹" to listOf("lalahsu"), "孙燕姿" to listOf("stefaniesun"),
"王力宏" to listOf("leehomwang", "wangleehom"), "陶喆" to listOf("davidtao"), "方大同" to listOf("khalilfong"),
"梁静茹" to listOf("fishleong"), "田馥甄" to listOf("hebetien"), "萧敬腾" to listOf("jamhsiao"),
"杨丞琳" to listOf("rainieyang"), "罗志祥" to listOf("showlo"), "潘玮柏" to listOf("wilberpan"),
"张惠妹" to listOf("amei", "amit"), "莫文蔚" to listOf("karenmok"), "李宇春" to listOf("chrislee"),
"许嵩" to listOf("vaexu", "xusong"), "汪峰" to listOf("wangfeng"), "朴树" to listOf("pushu"),
"李健" to listOf("lijian"), "赵雷" to listOf("zhaolei"), "陈粒" to listOf("chenli"),
"郭顶" to listOf("guoding"), "颜人中" to listOf("yanrenzhong"), "邓典" to listOf("dengdian"),
"单依纯" to listOf("shanyichun"), "袁娅维" to listOf("tiaray"), "刘宪华" to listOf("henrylau"),
"王嘉尔" to listOf("jacksonwang"), "张艺兴" to listOf("layzhang", "lay"), "鹿晗" to listOf("luhan"),
"吴亦凡" to listOf("krisswu"), "黄子韬" to listOf("ztao"), "蔡徐坤" to listOf("caixukun", "kun"),
"肖战" to listOf("xiaozhan"), "王一博" to listOf("wangyibo"), "易烊千玺" to listOf("jacksonyee"),
"王俊凯" to listOf("karrywang"), "王源" to listOf("roywang"), "刘德华" to listOf("andylau"),
"张学友" to listOf("jackycheung"), "郭富城" to listOf("aaronkwok"), "黎明" to listOf("leonlai"),
"周华健" to listOf("emilchau", "wakinchau"), "任贤齐" to listOf("richiejen"), "伍佰" to listOf("wubai"),
"苏打绿" to listOf("sodagreen"), "告五人" to listOf("accusefive"), "茄子蛋" to listOf("eggplantegg"),
"林宥嘉" to listOf("yogalin"), "卢广仲" to listOf("crowdlu"), "魏如萱" to listOf("waawei"),
"艾怡良" to listOf("eveai"), "徐若瑄" to listOf("vivianhsu"), "王心凌" to listOf("cyndiwang"),
"杨宗纬" to listOf("asikayang"), "张震岳" to listOf("ayuechang"), "谢霆锋" to listOf("nicholastse"),
"陈冠希" to listOf("edisonchen"), "容祖儿" to listOf("joeyyung"), "杨千嬅" to listOf("miriamyeung"),
"古巨基" to listOf("leoku"), "梁咏琪" to listOf("gigileung"), "郑秀文" to listOf("sammicheng"),
"凤凰传奇" to listOf("phoenixlegend"), "刀郎" to listOf("daolang"), "韩红" to listOf("hanhong"),
"那英" to listOf("naying"), "孙楠" to listOf("sunnan"), "毛阿敏" to listOf("maoamin"),
"腾格尔" to listOf("tengger"), "降央卓玛" to listOf("jamyangdolma"), "李玉刚" to listOf("liyugang"),
"龚琳娜" to listOf("gonglinna"), "萨顶顶" to listOf("sadingding"), "谭维维" to listOf("tanweiwei"),
"张靓颖" to listOf("janezhang"), "尚雯婕" to listOf("laureshang"), "周笔畅" to listOf("bibizhou"),
"郁可唯" to listOf("yisayu"), "张碧晨" to listOf("diamondzhang"), "黄龄" to listOf("huangling"),
"金志文" to listOf("jinzhiwen"), "胡彦斌" to listOf("tigerhu"), "阿杜" to listOf("adu"),
"林志炫" to listOf("terrylin"), "齐秦" to listOf("chyiqin"), "童安格" to listOf("angustung"),
"费玉清" to listOf("feiyuching"), "蔡琴" to listOf("tsaichin"), "邓丽君" to listOf("teresateng"),
"罗大佑" to listOf("lotayu"), "李宗盛" to listOf("jonathanlee"), "张雨生" to listOf("tomchang"),
"黄家驹" to listOf("wongkarkui"), "beyond" to listOf("beyond乐队"),
"米津玄师" to listOf("kenshiyonezu"), "宇多田光" to listOf("hikaruutada"),
"滨崎步" to listOf("ayumihamasaki"), "安室奈美惠" to listOf("namieamuro"),
"久石让" to listOf("joehisaishi"), "坂本龙一" to listOf("ryuichisakamoto"),
"防弹少年团" to listOf("bts"), "粉墨" to listOf("blackpink")
)
fun artistNames(v: String): List<String> =
v.split(Regex("[/、,，&+]|(?i)\\b(?:feat\\.|ft\\.|featuring|with|x)\\b"))
.map { norm(it)}.filter { it.isNotBlank()}
fun expand(names: List<String>): Set<String> {
val out = mutableSetOf<String>()
for (n in names) {
out += n
aliases[n]?.let { out += it}
for ((k, vs) in aliases) if (n in vs) out += k
}
return out
}
val wantTitle = coreTitle(title)
val wantTitleFull = norm(title)
val wantArtists = expand(artistNames(artist))
val wantAlbum = coreTitle(album)
if (wantTitle.isBlank() || wantArtists.isEmpty()) return null
fun titleScore(candidate: String): Int {
val c = coreTitle(candidate)
if (c.isBlank()) return 0
if (c == wantTitle || norm(candidate) == wantTitleFull) return 3
val shorter = minOf(c.length, wantTitle.length)
if (shorter >= 4 && (c.contains(wantTitle) || wantTitle.contains(c))) return 2
return 0
}
fun artistScore(candidate: String): Int {
val names = expand(artistNames(candidate))
if (names.any { it in wantArtists}) return 3
if (names.any { n -> n.length >= 3 && wantArtists.any { w -> w.length >= 3 && (n.contains(w) || w.contains(n))}}) return 2
return 0
}
val cachePrefs = context.getSharedPreferences("dynamic_cover_cache", Context.MODE_PRIVATE)
val cacheKey = "v3|" + norm(artist) + "|" + norm(title) + "|" + norm(album)
cachePrefs.getString(cacheKey, null)?.let { cached ->
val nl = cached.indexOf('\n')
if (nl > 0) {
val at = cached.substring(0, nl).toLongOrNull()?: 0L
val value = cached.substring(nl + 1)
val age = System.currentTimeMillis() - at
if (value.isBlank()) {
if (age < 6 * 3600_000L) return null
} else if (age < 30L * 24 * 3600_000L) {
if (value.startsWith("http")) return value
val f = File(value)
if (f.isFile && f.length() > 0L) return value
}
}
}
val queries = listOf(
listOf(artist, title).filter { it.isNotBlank()}.joinToString(" "),
listOf(title, album).filter { it.isNotBlank()}.joinToString(" "),
listOf(artist, album).filter { it.isNotBlank()}.joinToString(" "),
title
).filter { it.isNotBlank()}.distinct()
var searchedOk = false
val matched = LinkedHashMap<String, Triple<String, String, Int>>()
for (query in queries) {
val songs = runCatching {
searchResults(context, query, "songs").obj("songs")?.arr("data")?.objects().orEmpty()
}.onSuccess { searchedOk = true}.getOrDefault(emptyList())
for (row in songs) {
val attrs = row.obj("attributes")?: continue
val tScore = titleScore(attrs.optString("name"))
if (tScore == 0) continue
val aScore = artistScore(attrs.optString("artistName"))
val albumName = attrs.optString("albumName")
val albumHit = wantAlbum.isNotBlank() && coreTitle(albumName) == wantAlbum
val total = tScore + aScore + if (albumHit) 2 else 0
if (!(tScore >= 2 && aScore >= 2) &&!(tScore == 3 && albumHit)) continue
val songId = row.optString("id").takeIf { it.isNotBlank()}?: continue
val relAlbumId = row.obj("relationships")?.obj("albums")?.arr("data")?.objects()
?.firstOrNull()?.optString("id").orEmpty()
val old = matched[songId]
if (old == null || total > old.third) matched[songId] = Triple(albumName, relAlbumId, total)
}
if (matched.values.any { it.third >= 6}) break
}
val ordered = matched.entries.sortedByDescending { it.value.third}
var found: String? = null
outer@ for ((songId, albumInfo) in ordered.take(6)) {
val albumIds = mutableListOf<String>()
if (albumInfo.second.isNotBlank()) albumIds.add(albumInfo.second)
if (albumIds.isEmpty()) {
runCatching { catalog(context, "songs/$songId?include=albums")}.getOrNull()
?.arr("data")?.objects()?.firstOrNull()
?.obj("relationships")?.obj("albums")?.arr("data")?.objects()
?.forEach { rel -> rel.optString("id").takeIf { it.isNotBlank()}?.let { albumIds.add(it)}}
}
if (albumIds.isEmpty() && albumInfo.first.isNotBlank()) {
val albumQuery = listOf(artist, albumInfo.first).joinToString(" ")
val albums = runCatching {
searchResults(context, albumQuery, "albums").obj("albums")?.arr("data")?.objects().orEmpty()
}.getOrDefault(emptyList())
for (row in albums) {
val attrs = row.obj("attributes")?: continue
if (coreTitle(attrs.optString("name"))!= coreTitle(albumInfo.first)) continue
if (artistScore(attrs.optString("artistName")) == 0 &&
!(wantAlbum.isNotBlank() && coreTitle(attrs.optString("name")) == wantAlbum)) continue
row.optString("id").takeIf { it.isNotBlank()}?.let { albumIds.add(it)}
}
}
for (albumId in albumIds.distinct()) {
val detail = runCatching {
catalog(context, "albums/$albumId?extend=editorialVideo")
}.getOrNull()?: continue
val attrs = detail.arr("data").objects().firstOrNull()?.obj("attributes")?: continue
val albumArtist = attrs.optString("artistName")
val albumName = attrs.optString("name")
if (artistScore(albumArtist) == 0 && norm(albumArtist)!= "variousartists" &&
!(wantAlbum.isNotBlank() && coreTitle(albumName) == wantAlbum)) continue
val video = attrs.obj("editorialVideo")?: continue
for (key in listOf("motionDetailSquare", "motionDetailTall", "motionSquareVideo1x1", "motionTallVideo3x4")) {
val url = video.obj(key)?.optString("video").orEmpty()
if (url.isNotBlank()) { found = url; break@outer}
}
}
}
val local = found?.let { downloadDynamicCover(context, cacheKey, it)}
val result = local?: found
if (result!= null || searchedOk) {
cachePrefs.edit().putString(cacheKey, System.currentTimeMillis().toString() + "\n" + result.orEmpty()).apply()
}
return result
}

    private fun fetchBytesText(url: String): String? = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000; conn.readTimeout = 12000
        conn.setRequestProperty("User-Agent", UA)
        val code = conn.responseCode
        val text = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else null
        conn.disconnect(); text
    }.getOrNull()

    private fun playlistAttr(line: String, name: String): String? {
        val m = Regex("(?:^|[:,])" + Regex.escape(name) + "=\"([^\"]*)\"|(?:^|[:,])" + Regex.escape(name) + "=([^,]*)").find(line) ?: return null
        return (m.groupValues[1].ifBlank { m.groupValues[2] }).trim().ifBlank { null }
    }

    private fun downloadDynamicCover(context: Context, cacheKey: String, masterUrl: String): String? {
        if (!masterUrl.contains(".m3u8")) return null
        repeat(3) { attempt ->
            runCatching {
                val master = fetchBytesText(masterUrl) ?: error("master")
                var bestUrl: String? = null; var bestSide = 0; var bestBw = Long.MAX_VALUE
                val lines = master.lines()
                for (i in 0 until lines.size - 1) {
                    val line = lines[i].trim()
                    if (!line.startsWith("#EXT-X-STREAM-INF:")) continue
                    val codecs = playlistAttr(line, "CODECS") ?: continue
                    if (!codecs.startsWith("avc1")) continue
                    val range = playlistAttr(line, "VIDEO-RANGE")
                    if (range != null && range != "SDR") continue
                    val res = playlistAttr(line, "RESOLUTION") ?: continue
                    val wh = res.split('x'); if (wh.size != 2) continue
                    val w = wh[0].toIntOrNull() ?: 0; val h = wh[1].toIntOrNull() ?: 0
                    val side = maxOf(w, h); if (side <= 0 || side > 1080) continue
                    val bw = playlistAttr(line, "BANDWIDTH")?.toLongOrNull() ?: Long.MAX_VALUE
                    if (side > bestSide || (side == bestSide && bw < bestBw)) {
                        bestUrl = URL(URL(masterUrl), lines[i + 1].trim()).toString(); bestSide = side; bestBw = bw
                    }
                }
                val variant = bestUrl ?: error("variant")
                val media = fetchBytesText(variant) ?: error("media")
                var fileUrl: String? = null; var nextOffset = 0L; var pending: String? = null
                val ranges = mutableListOf<Pair<Long, Long>>()
                fun parseRange(spec: String?, fallback: Long): Pair<Long, Long>? {
                    if (spec == null) return null
                    val clean = spec.replace("\"", "").trim()
                    val at = clean.indexOf('@')
                    val len = (if (at < 0) clean else clean.substring(0, at)).trim().toLongOrNull() ?: return null
                    val off = if (at < 0) fallback else clean.substring(at + 1).trim().toLongOrNull() ?: return null
                    return if (len > 0 && off >= 0) off to len else null
                }
                for (raw in media.lines()) {
                    val line = raw.trim()
                    when {
                        line.startsWith("#EXT-X-MAP:") -> {
                            fileUrl = URL(URL(variant), playlistAttr(line, "URI") ?: error("map")).toString()
                            val r = parseRange(playlistAttr(line, "BYTERANGE"), 0L) ?: error("maprange")
                            ranges += r; nextOffset = r.first + r.second
                        }
                        line.startsWith("#EXT-X-BYTERANGE:") -> pending = line.removePrefix("#EXT-X-BYTERANGE:").trim()
                        line.isNotEmpty() && !line.startsWith("#") -> {
                            val uri = URL(URL(variant), line).toString()
                            if (fileUrl == null) fileUrl = uri
                            if (fileUrl != uri) error("multi")
                            val r = parseRange(pending, nextOffset) ?: error("range")
                            pending = null; ranges += r; nextOffset = r.first + r.second
                        }
                    }
                }
                val src = fileUrl ?: error("src")
                if (ranges.isEmpty()) error("empty")
                val dir = File(context.filesDir, "dynamic_cover").apply { mkdirs() }
                val name = MessageDigest.getInstance("MD5").digest(cacheKey.toByteArray())
                    .joinToString("") { "%02x".format(it) } + ".mp4"
                val outFile = File(dir, name)
                if (outFile.isFile && outFile.length() > 0L) return outFile.absolutePath
                val frag = File(dir, "$name.frag"); val tmp = File(dir, "$name.tmp")
                try {
                    var total = 0L
                    FileOutputStream(frag).use { os ->
                        var i = 0
                        while (i < ranges.size) {
                            val from = ranges[i].first; var to = from + ranges[i].second; var j = i + 1
                            while (j < ranges.size && ranges[j].first == to) { to += ranges[j].second; j++ }
                            total += to - from; if (total > 40L * 1024 * 1024) error("big")
                            val conn = URL(src).openConnection() as HttpURLConnection
                            conn.connectTimeout = 8000; conn.readTimeout = 15000
                            conn.setRequestProperty("User-Agent", UA)
                            conn.setRequestProperty("Range", "bytes=$from-${to - 1}")
                            val code = conn.responseCode
                            if (code != 206 && !(code == 200 && from == 0L)) { conn.disconnect(); error("range $code") }
                            var got = 0L; val want = to - from; val buf = ByteArray(65536)
                            conn.inputStream.use { input ->
                                while (got < want) {
                                    val read = input.read(buf, 0, minOf(buf.size.toLong(), want - got).toInt())
                                    if (read <= 0) break
                                    os.write(buf, 0, read); got += read
                                }
                            }
                            conn.disconnect()
                            if (got != want) error("short")
                            i = j
                        }
                    }
                    remuxDynamicCover(frag, tmp)
                    if (outFile.exists()) outFile.delete()
                    if (!tmp.renameTo(outFile)) error("rename")
                    trimDynamicCoverCache(dir, outFile)
                    return outFile.absolutePath
                } finally { frag.delete(); tmp.delete() }
            }
            if (attempt < 2) Thread.sleep(600L * (attempt + 1))
        }
        return null
    }

    private fun trimDynamicCoverCache(dir: File, keep: File) {
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp4") }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (f in files) {
            if (total <= 256L * 1024 * 1024) break
            if (f.absolutePath == keep.absolutePath) continue
            total -= f.length(); f.delete()
        }
    }

    private fun remuxDynamicCover(src: File, dst: File) {
        val extractor = MediaExtractor(); var muxer: MediaMuxer? = null; var started = false
        try {
            extractor.setDataSource(src.path)
            var track = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("video/avc")) { track = i; break }
            }
            if (track < 0) error("no track")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            muxer = MediaMuxer(dst.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrack = muxer.addTrack(format); muxer.start(); started = true
            val cap = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 4 * 1024 * 1024
            val buffer = ByteBuffer.allocate(maxOf(cap, 1024 * 1024))
            val info = MediaCodec.BufferInfo(); var origin = -1L; var samples = 0
            while (true) {
                buffer.clear(); val n = extractor.readSampleData(buffer, 0); if (n < 0) break
                val t = extractor.sampleTime; if (origin < 0L) origin = t
                val flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, n, maxOf(0L, t - origin), flags)
                muxer.writeSampleData(outTrack, buffer, info); samples++; extractor.advance()
            }
            if (samples == 0) error("no samples")
        } finally {
            extractor.release()
            if (muxer != null) { runCatching { if (started) muxer.stop() }; runCatching { muxer.release() } }
        }
    }

    fun songById(context: Context, songId: String): NeteaseTrack? = runCatching {
        catalog(context, "songs/$songId").arr("data").objects().firstOrNull()?.let { song(it) }
    }.getOrNull()

    fun albumTracks(context: Context, albumId: String): List<NeteaseTrack> =
        pagedTracks(context, "/v1/catalog/${storefront(context)}/albums/$albumId/tracks?limit=100", false)

    fun artistTopSongs(context: Context, artistId: String): List<NeteaseTrack> =
        catalog(context, "artists/$artistId/view/top-songs").arr("data").objects()
            .mapNotNull { song(it) }

    fun playlistTracks(context: Context, extraId: String): List<NeteaseTrack> =
        if (extraId.startsWith("catalog:")) {
            pagedTracks(
                context,
                "/v1/catalog/${storefront(context)}/playlists/${extraId.removePrefix("catalog:")}/tracks?limit=100",
                false
            )
        } else {
            pagedTracks(context, "/v1/me/library/playlists/$extraId/tracks?limit=100&include=catalog", true)
        }

    fun albumInfo(context: Context, albumId: String): Netease.SearchAlbum? = runCatching {
        val row = catalog(context, "albums/$albumId").arr("data").objects().firstOrNull()
            ?: return@runCatching null
        val attrs = row.obj("attributes") ?: return@runCatching null
        val name = attrs.optString("name")
        if (name.isBlank()) return@runCatching null
        Netease.SearchAlbum(
            id = albumId.toLongOrNull() ?: albumId.hashCode().toLong(),
            name = name,
            artist = attrs.optString("artistName"),
            coverUrl = artwork(attrs),
            source = "apple",
            extraId = albumId,
            trackCount = attrs.optInt("trackCount")
        )
    }.getOrNull()

    fun artistInfo(context: Context, artistId: String): Netease.SearchArtist? = runCatching {
        val row = catalog(context, "artists/$artistId").arr("data").objects().firstOrNull()
            ?: return@runCatching null
        val attrs = row.obj("attributes") ?: return@runCatching null
        val name = attrs.optString("name")
        if (name.isBlank()) return@runCatching null
        Netease.SearchArtist(
            id = artistId.toLongOrNull() ?: artistId.hashCode().toLong(),
            name = name,
            avatarUrl = artwork(attrs),
            albumCount = 0,
            musicCount = 0,
            source = "apple",
            extraId = artistId
        )
    }.getOrNull()

    fun playlistInfo(context: Context, extraId: String): NeteasePlaylist? = runCatching {
        val row = if (extraId.startsWith("catalog:")) {
            catalog(context, "playlists/${extraId.removePrefix("catalog:")}")
                .arr("data").objects().firstOrNull()
        } else {
            get(
                "https://amp-api.music.apple.com/v1/me/library/playlists/$extraId",
                userToken = true
            ).arr("data").objects().firstOrNull()
        } ?: return@runCatching null
        val attrs = row.obj("attributes") ?: return@runCatching null
        val name = attrs.optString("name")
        if (name.isBlank()) return@runCatching null
        NeteasePlaylist(
            id = extraId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = name,
            coverUrl = artwork(attrs),
            trackCount = 0,
            playCount = 0,
            source = "apple",
            extraId = extraId
        )
    }.getOrNull()

    fun libraryPlaylists(): List<NeteasePlaylist> {
        val root = get("https://amp-api.music.apple.com/v1/me/library/playlists?limit=100", userToken = true)
        return root.arr("data").objects().mapNotNull { row ->
            val attrs = row.obj("attributes") ?: return@mapNotNull null
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NeteasePlaylist(
                id = id.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = attrs.optString("name"),
                coverUrl = artwork(attrs),
                trackCount = 0,
                playCount = 0,
                source = "apple",
                extraId = id
            )
        }
    }

    private fun catalogSf(sf: String, path: String): JSONObject =
        get("https://amp-api.music.apple.com/v1/catalog/$sf/$path")

    private fun playlistRow(row: JSONObject): NeteasePlaylist? {
        val attrs = row.obj("attributes") ?: return null
        val id = row.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = attrs.optString("name").takeIf { it.isNotBlank() } ?: return null
        return NeteasePlaylist(
            id = id.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = name,
            coverUrl = artwork(attrs),
            trackCount = 0,
            playCount = 0,
            source = "apple",
            extraId = "catalog:$id"
        )
    }

    private fun collectTyped(element: Any?, type: String, out: MutableList<JSONObject>) {
        when (element) {
            is JSONObject -> {
                if (element.optString("type") == type && element.obj("attributes") != null) {
                    out.add(element)
                }
                val keys = element.keys()
                while (keys.hasNext()) collectTyped(element.opt(keys.next()), type, out)
            }
            is JSONArray -> for (i in 0 until element.length()) {
                collectTyped(element.opt(i), type, out)
            }
        }
    }

    private fun searchPlaylistsSf(sf: String, query: String): List<NeteasePlaylist> =
        catalogSf(sf, "search?term=${enc(query)}&types=playlists&limit=25")
            .obj("results")?.obj("playlists")?.arr("data")?.objects()
            ?.mapNotNull { playlistRow(it) }.orEmpty()

    private fun chartsRoot(sf: String): JSONObject =
        catalogSf(sf, "charts?types=songs,playlists&limit=25")

    private fun chartData(root: JSONObject): Pair<List<NeteasePlaylist>, List<NeteaseTrack>> {
        val results = root.obj("results") ?: JSONObject()
        val playlists = results.arr("playlists").objects()
            .flatMap { it.arr("data").objects() }.mapNotNull { playlistRow(it) }
        val songs = results.arr("songs").objects()
            .flatMap { it.arr("data").objects() }.mapNotNull { song(it) }
        return playlists to songs
    }

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sf = "cn"
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            var (playlists, songs) = chartData(chartsRoot(sf))
            if (playlists.isEmpty() && songs.isEmpty()) {
                val fallback = chartData(chartsRoot("us"))
                playlists = fallback.first
                songs = fallback.second
            }
            val entries = mutableListOf<NeteasePlaylist>()
            if (songs.isNotEmpty()) {
                entries.add(
                    NeteasePlaylist(
                        id = "hub:charts-songs".hashCode().toLong()
                            .let { if (it <= 0) -it + 1 else it },
                        name = "热门歌曲榜",
                        coverUrl = songs.first().coverUrl,
                        trackCount = songs.size,
                        playCount = 0,
                        source = "apple",
                        extraId = "hub:charts-songs"
                    )
                )
            }
            entries.addAll(playlists.distinctBy { it.extraId })
            if (entries.isNotEmpty()) sections.add("排行榜" to entries.take(20))
        }
        runCatching {
            val found = mutableListOf<JSONObject>()
            runCatching {
                val root = get(
                    "https://amp-api.music.apple.com/v1/editorial/$sf/groupings" +
                        "?platform=web&extend=editorialArtwork"
                )
                collectTyped(root, "playlists", found)
            }
            var list = found.mapNotNull { playlistRow(it) }.distinctBy { it.extraId }
            if (list.size < 3) {
                val merged = mutableListOf<NeteasePlaylist>()
                merged.addAll(list)
                for (term in listOf("Updated Playlists", "Trending", "New Music Daily", "Today's Hits")) {
                    runCatching { merged.addAll(searchPlaylistsSf(sf, term)) }
                    if (merged.distinctBy { it.extraId }.size >= 20) break
                }
                list = merged.distinctBy { it.extraId }
            }
            if (list.isNotEmpty()) sections.add("浏览精选" to list.take(20))
        }
        runCatching {
            var added = 0
            runCatching {
                val activities = catalogSf(sf, "activities?limit=25").arr("data").objects()
                for (activity in activities) {
                    if (added >= 4) break
                    val id = activity.optString("id").takeIf { it.isNotBlank() }
                    val name = activity.obj("attributes")?.optString("name").orEmpty()
                    if (id != null && name.isNotBlank()) {
                        runCatching {
                            val list = catalogSf(sf, "activities/$id/relationships/playlists?limit=10")
                                .arr("data").objects().mapNotNull { playlistRow(it) }
                                .distinctBy { it.extraId }.take(10)
                            if (list.isNotEmpty()) {
                                sections.add(name to list)
                                added++
                            }
                        }
                    }
                }
            }
            if (added == 0) {
                val genres = runCatching { catalogSf(sf, "genres").arr("data").objects() }
                    .getOrDefault(emptyList())
                val names = if (genres.isNotEmpty()) {
                    genres.mapNotNull { row ->
                        val name = row.obj("attributes")?.optString("name").orEmpty()
                        if (name.isBlank()) null else row.optString("id") to name
                    }.take(8)
                } else {
                    listOf("" to "流行", "" to "摇滚", "" to "电子", "" to "心情")
                }
                for ((id, name) in names) {
                    if (added >= 4) break
                    val related = runCatching {
                        if (id.isBlank()) emptyList()
                        else catalogSf(sf, "genres/$id/relationships/playlists?limit=10")
                            .arr("data").objects().mapNotNull { playlistRow(it) }
                    }.getOrDefault(emptyList())
                    val list = (if (related.isNotEmpty()) related
                    else runCatching { searchPlaylistsSf(sf, name) }.getOrDefault(emptyList()))
                        .distinctBy { it.extraId }.take(10)
                    if (list.isNotEmpty()) {
                        sections.add(name to list)
                        added++
                    }
                }
            }
        }
        if (loggedIn()) {
            runCatching {
                val list = libraryPlaylists()
                if (list.isNotEmpty()) sections.add("我的歌单" to list)
            }
        }
        return sections
    }

    fun hubTracks(extraId: String): List<NeteaseTrack> = runCatching {
        when (extraId) {
            "hub:charts-songs", "hub:charts" -> {
                var songs = chartData(chartsRoot("cn")).second
                if (songs.isEmpty()) songs = chartData(chartsRoot("us")).second
                songs.distinctBy { it.extraId }
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
}

object YouTubeMusic {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CLIENT_VERSION = "1.20251201.01.00"
    private const val SONGS_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"

    fun loggedIn(context: Context): Boolean {
        if (context.getSharedPreferences("youtube_auth", Context.MODE_PRIVATE)
                .getBoolean("confirmed", false)
        ) return true
        return listOf("https://music.youtube.com", "https://www.youtube.com").any { url ->
            CookieManager.getInstance().getCookie(url)?.contains("SAPISID=") == true
        }
    }

    fun confirmLogin(context: Context) {
        context.getSharedPreferences("youtube_auth", Context.MODE_PRIVATE)
            .edit().putBoolean("confirmed", true).apply()
    }

    fun logout(context: Context) {
        val cm = CookieManager.getInstance()
        listOf(
            "https://music.youtube.com", "https://www.youtube.com",
            "https://accounts.google.com", "https://www.google.com"
        ).forEach { url ->
            cm.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }
                ?.filter { it.isNotEmpty() }?.forEach { name ->
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/")
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=.youtube.com")
                    cm.setCookie(url, "$name=; Max-Age=0; Path=/; Domain=.google.com")
                }
        }
        cm.flush()
        context.getSharedPreferences("youtube_auth", Context.MODE_PRIVATE)
            .edit().remove("confirmed").apply()
    }

    private fun contextBody(): JSONObject = JSONObject().put(
        "context", JSONObject().put(
            "client", JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", CLIENT_VERSION)
                .put("hl", "zh-CN")
                .put("gl", "US")
        )
    )

    private fun authHeaders(): Map<String, String> {
        val cookie = CookieManager.getInstance().getCookie("https://music.youtube.com")
            ?: throw IOException("请先在设置-音源登录 YouTube Music")
        val jar = cookie.split(';').associate {
            it.substringBefore('=').trim() to it.substringAfter('=', "").trim()
        }
        val sapisid = jar["SAPISID"] ?: jar["__Secure-3PAPISID"]
            ?: throw IOException("请先在设置-音源登录 YouTube Music")
        val ts = System.currentTimeMillis() / 1000
        val origin = "https://music.youtube.com"
        val hash = MessageDigest.getInstance("SHA-1")
            .digest("$ts $sapisid $origin".toByteArray())
            .joinToString("") { "%02x".format(it) }
        return mapOf(
            "Cookie" to cookie,
            "Authorization" to "SAPISIDHASH ${ts}_$hash",
            "Origin" to origin,
            "X-Origin" to origin,
            "X-Goog-AuthUser" to "0"
        )
    }

    private fun post(path: String, body: JSONObject, headers: Map<String, String>): JSONObject {
        val (code, text) = httpRequest(
            "https://music.youtube.com/youtubei/v1/$path?prettyPrint=false",
            method = "POST",
            body = body.toString(),
            headers = headers + mapOf(
                "User-Agent" to UA,
                "Content-Type" to "application/json"
            )
        )
        if (code !in 200..299) throw IOException("YouTube Music 请求失败（$code），可能需要登录或当前网络不可用")
        return JSONObject(text)
    }

    private fun collect(element: Any?, key: String, out: MutableList<JSONObject>) {
        when (element) {
            is JSONObject -> {
                val keys = element.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = element.opt(k)
                    if (k == key && v is JSONObject) out.add(v) else collect(v, key, out)
                }
            }
            is JSONArray -> for (i in 0 until element.length()) collect(element.opt(i), key, out)
        }
    }

    private fun JSONObject.path(vararg keys: String): String {
        var cur: Any? = this
        for (k in keys) cur = (cur as? JSONObject)?.opt(k) ?: return ""
        return (cur as? String).orEmpty()
    }

    private fun JSONObject.pathObj(vararg keys: String): JSONObject? {
        var cur: Any? = this
        for (k in keys) cur = (cur as? JSONObject)?.opt(k) ?: return null
        return cur as? JSONObject
    }

    private fun runsText(runs: JSONArray?): String =
        runs?.objects()?.joinToString("") { it.optString("text") }.orEmpty()

    private fun pageType(run: JSONObject): String = run.path(
        "navigationEndpoint", "browseEndpoint", "browseEndpointContextSupportedConfigs",
        "browseEndpointContextMusicConfig", "pageType"
    )

    private fun bigThumb(url: String): String =
        url.replace(Regex("""=w\d+-h\d+[^/]*$"""), "=w600-h600-l90-rj")

    private fun parseDuration(text: String): Long =
        text.split(':').fold(0L) { acc, part -> acc * 60 + (part.toLongOrNull() ?: 0) } * 1000

    private fun parseSong(item: JSONObject): NeteaseTrack? {
        val columns = item.optJSONArray("flexColumns") ?: return null
        fun runs(index: Int): List<JSONObject> =
            columns.optJSONObject(index)?.pathObj("musicResponsiveListItemFlexColumnRenderer", "text")
                ?.optJSONArray("runs")?.objects().orEmpty()
        val titleRuns = runs(0)
        val title = titleRuns.joinToString("") { it.optString("text") }.ifBlank { return null }
        val videoId = item.pathObj("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: titleRuns.firstNotNullOfOrNull {
                it.path("navigationEndpoint", "watchEndpoint", "videoId").takeIf { id -> id.isNotBlank() }
            } ?: return null
        val meta = runs(1)
        val artists = meta.filter { pageType(it) == "MUSIC_PAGE_TYPE_ARTIST" }
            .joinToString(" / ") { it.optString("text") }
            .ifBlank { meta.firstOrNull()?.optString("text").orEmpty() }
        val album = meta.firstOrNull { pageType(it) == "MUSIC_PAGE_TYPE_ALBUM" }
            ?.optString("text").orEmpty()
        val durationText = meta.map { it.optString("text") }
            .lastOrNull { Regex("""^\d{1,2}(:\d{2}){1,2}$""").matches(it) }
        val thumbs = item.pathObj("thumbnail", "musicThumbnailRenderer", "thumbnail")
            ?.optJSONArray("thumbnails")
        val cover = thumbs?.objects()?.lastOrNull()?.optString("url")?.let { bigThumb(it) }.orEmpty()
        return NeteaseTrack(
            id = videoId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = title,
            artists = artists,
            album = album,
            coverUrl = cover,
            durationMs = durationText?.let { parseDuration(it) } ?: 0L,
            source = "youtube",
            extraId = videoId
        )
    }

    private fun searchRows(query: String, filter: String): List<JSONObject> {
        val body = contextBody().put("query", query).put("params", filter)
        val root = post("search", body, mapOf("Origin" to "https://music.youtube.com"))
        val items = mutableListOf<JSONObject>()
        collect(root, "musicResponsiveListItemRenderer", items)
        return items
    }

    fun searchSongs(query: String): List<NeteaseTrack> =
        searchRows(query, SONGS_FILTER).mapNotNull { parseSong(it) }.distinctBy { it.extraId }

    fun searchAlbums(query: String): List<Netease.SearchAlbum> =
        searchRows(query, SONGS_FILTER.replace("QII", "QIY")).mapNotNull { row ->
            val browseId = row.path("navigationEndpoint", "browseEndpoint", "browseId")
                .takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val columns = row.optJSONArray("flexColumns") ?: return@mapNotNull null
            fun runs(index: Int): List<JSONObject> =
                columns.optJSONObject(index)?.pathObj("musicResponsiveListItemFlexColumnRenderer", "text")
                    ?.optJSONArray("runs")?.objects().orEmpty()
            val title = runs(0).firstOrNull()?.optString("text")?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val artist = runs(1).filter { pageType(it) == "MUSIC_PAGE_TYPE_ARTIST" }
                .joinToString(" / ") { it.optString("text") }
            val thumbs = row.pathObj("thumbnail", "musicThumbnailRenderer", "thumbnail")
                ?.optJSONArray("thumbnails")
            Netease.SearchAlbum(
                id = browseId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                artist = artist,
                coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")?.let { bigThumb(it) }.orEmpty(),
                source = "youtube",
                extraId = browseId
            )
        }

    fun searchArtists(query: String): List<Netease.SearchArtist> =
        searchRows(query, SONGS_FILTER.replace("QII", "QIQ")).mapNotNull { row ->
            val browseId = row.path("navigationEndpoint", "browseEndpoint", "browseId")
                .takeIf { it.startsWith("UC") } ?: return@mapNotNull null
            val columns = row.optJSONArray("flexColumns") ?: return@mapNotNull null
            val title = columns.optJSONObject(0)
                ?.pathObj("musicResponsiveListItemFlexColumnRenderer", "text")
                ?.optJSONArray("runs")?.objects()?.firstOrNull()?.optString("text")
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val thumbs = row.pathObj("thumbnail", "musicThumbnailRenderer", "thumbnail")
                ?.optJSONArray("thumbnails")
            Netease.SearchArtist(
                id = browseId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                avatarUrl = thumbs?.objects()?.lastOrNull()?.optString("url")?.let { bigThumb(it) }.orEmpty(),
                albumCount = 0,
                musicCount = 0,
                source = "youtube",
                extraId = browseId
            )
        }

    fun searchPlaylists(query: String): List<NeteasePlaylist> =
        searchRows(query, SONGS_FILTER.replace("QII", "QIA")).mapNotNull { row ->
            val browseId = row.path("navigationEndpoint", "browseEndpoint", "browseId")
                .takeIf { it.startsWith("VL") } ?: return@mapNotNull null
            val columns = row.optJSONArray("flexColumns") ?: return@mapNotNull null
            val title = columns.optJSONObject(0)
                ?.pathObj("musicResponsiveListItemFlexColumnRenderer", "text")
                ?.optJSONArray("runs")?.objects()?.firstOrNull()?.optString("text")
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val thumbs = row.pathObj("thumbnail", "musicThumbnailRenderer", "thumbnail")
                ?.optJSONArray("thumbnails")
            NeteasePlaylist(
                id = browseId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")?.let { bigThumb(it) }.orEmpty(),
                trackCount = 0,
                playCount = 0,
                source = "youtube",
                extraId = browseId.removePrefix("VL")
            )
        }

    private fun anonymousHeaders(): Map<String, String> = mapOf(
        "Origin" to "https://music.youtube.com",
        "Cookie" to "SOCS=CAI; CONSENT=YES+cb.20240101-00-p0.en+FX+1"
    )

    private fun browse(
        browseId: String?,
        continuation: String? = null,
        params: String? = null,
        anonymous: Boolean = false
    ): JSONObject {
        val body = contextBody()
        if (browseId != null) body.put("browseId", browseId)
        if (continuation != null) body.put("continuation", continuation)
        if (params != null) body.put("params", params)
        val headers = if (anonymous) anonymousHeaders() else runCatching { authHeaders() }.getOrElse {
            if (browseId == "FEmusic_liked_playlists" || browseId == "VLLM") throw it
            anonymousHeaders()
        }
        return post("browse", body, headers)
    }

    private fun browseTracksOnce(browseId: String, anonymous: Boolean): List<NeteaseTrack> {
        val out = mutableListOf<NeteaseTrack>()
        var root = browse(browseId, anonymous = anonymous)
        var pages = 0
        while (true) {
            val items = mutableListOf<JSONObject>()
            collect(root, "musicResponsiveListItemRenderer", items)
            items.mapNotNullTo(out) { parseSong(it) }
            val token = findContinuation(root) ?: break
            if (++pages >= 50) break
            root = browse(null, token, anonymous = anonymous)
        }
        return out.distinctBy { it.extraId }
    }


    private fun parseLockupTracks(root: JSONObject): List<NeteaseTrack> {
        val items = mutableListOf<JSONObject>()
        collect(root, "lockupViewModel", items)
        return items.mapNotNull { item ->
            val videoId = item.optString("contentId").takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val meta = item.pathObj("metadata", "lockupMetadataViewModel")
                ?: return@mapNotNull null
            val title = meta.pathObj("title")?.optString("content")
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rows = meta.pathObj("metadata", "contentMetadataViewModel")
                ?.optJSONArray("metadataRows")
            val artists = rows?.optJSONObject(0)?.optJSONArray("metadataParts")
                ?.optJSONObject(0)?.pathObj("text")?.optString("content").orEmpty()
            val sources = item.pathObj("contentImage", "thumbnailViewModel", "image")
                ?.optJSONArray("sources")
            val cover = sources?.objects()?.lastOrNull()?.optString("url")
                ?.takeIf { it.isNotBlank() }
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            val badges = mutableListOf<JSONObject>()
            collect(item, "thumbnailBadgeViewModel", badges)
            val durationText = badges.firstNotNullOfOrNull { badge ->
                badge.optString("text").takeIf {
                    Regex("^\\d{1,2}(:\\d{2}){1,2}$").matches(it)
                }
            }
            NeteaseTrack(
                id = videoId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                artists = artists,
                album = "",
                coverUrl = cover,
                durationMs = durationText?.let { parseDuration(it) } ?: 0L,
                source = "youtube",
                extraId = videoId
            )
        }.distinctBy { it.extraId }
    }

    private fun webClientPlaylistTracks(playlistId: String): List<NeteaseTrack> {
        val body = JSONObject().put(
            "context", JSONObject().put(
                "client", JSONObject()
                    .put("clientName", "WEB")
                    .put("clientVersion", "2.20251201.01.00")
                    .put("hl", "zh-CN")
                    .put("gl", "US")
            )
        ).put("browseId", "VL$playlistId")
        val (code, text) = httpRequest(
            "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
            method = "POST",
            body = body.toString(),
            headers = mapOf(
                "User-Agent" to UA,
                "Content-Type" to "application/json",
                "Origin" to "https://www.youtube.com",
                "Cookie" to "SOCS=CAI; CONSENT=YES+cb.20240101-00-p0.en+FX+1"
            )
        )
        if (code !in 200..299) throw IOException("YouTube 网页版请求失败（$code）")
        val root = JSONObject(text)
        val lockups = parseLockupTracks(root)
        if (lockups.isNotEmpty()) return lockups
        val items = mutableListOf<JSONObject>()
        collect(root, "playlistVideoRenderer", items)
        return items.mapNotNull { item ->
            val videoId = item.optString("videoId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = runsText(item.pathObj("title")?.optJSONArray("runs"))
                .ifBlank { item.pathObj("title")?.optString("simpleText").orEmpty() }
                .takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val artists = runsText(item.pathObj("shortBylineText")?.optJSONArray("runs"))
                .ifBlank { runsText(item.pathObj("longBylineText")?.optJSONArray("runs")) }
            val thumbs = item.pathObj("thumbnail")?.optJSONArray("thumbnails")
            NeteaseTrack(
                id = videoId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                artists = artists,
                album = "",
                coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")
                    ?.let { bigThumb(it) }
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                durationMs = item.optString("lengthSeconds").toLongOrNull()?.times(1000L) ?: 0L,
                source = "youtube",
                extraId = videoId
            )
        }.distinctBy { it.extraId }
    }

    private fun playlistPageTracks(playlistId: String): List<NeteaseTrack> {
        val (code, text) = httpRequest(
            "https://www.youtube.com/playlist?list=" + enc(playlistId) + "&hl=zh-CN",
            headers = mapOf(
                "User-Agent" to UA,
                "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
                "Cookie" to "SOCS=CAI; CONSENT=YES+cb.20240101-00-p0.en+FX+1"
            )
        )
        if (code !in 200..299) throw IOException("YouTube 歌单页请求失败（$code）")
        val marker = text.indexOf("ytInitialData")
        val brace = if (marker >= 0) text.indexOf('{', marker) else -1
        if (brace < 0) throw IOException("YouTube 歌单页没有返回歌单数据（可能被地区或登录墙拦截）")
        val root = runCatching {
            org.json.JSONTokener(text.substring(brace)).nextValue() as? JSONObject
        }.getOrNull() ?: throw IOException("YouTube 歌单页数据解析失败")
        val lockups = parseLockupTracks(root)
        if (lockups.isNotEmpty()) return lockups
        val items = mutableListOf<JSONObject>()
        collect(root, "playlistVideoRenderer", items)
        return items.mapNotNull { item ->
            val videoId = item.optString("videoId").takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = runsText(item.pathObj("title")?.optJSONArray("runs"))
                .ifBlank { item.pathObj("title")?.optString("simpleText").orEmpty() }
                .takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NeteaseTrack(
                id = videoId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                artists = runsText(item.pathObj("shortBylineText")?.optJSONArray("runs")),
                album = "",
                coverUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                durationMs = item.optString("lengthSeconds").toLongOrNull()?.times(1000L) ?: 0L,
                source = "youtube",
                extraId = videoId
            )
        }.distinctBy { it.extraId }
    }

    private fun findContinuation(element: Any?): String? {
        when (element) {
            is JSONObject -> {
                element.pathObj("continuationCommand")?.optString("token")
                    ?.takeIf { it.isNotBlank() }?.let { return it }
                element.pathObj("nextContinuationData")?.optString("continuation")
                    ?.takeIf { it.isNotBlank() }?.let { return it }
                val keys = element.keys()
                while (keys.hasNext()) findContinuation(element.opt(keys.next()))?.let { return it }
            }
            is JSONArray -> for (i in 0 until element.length()) {
                findContinuation(element.opt(i))?.let { return it }
            }
        }
        return null
    }

    fun browseTracks(browseId: String): List<NeteaseTrack> {
        val first = runCatching { browseTracksOnce(browseId, anonymous = false) }
        if (first.getOrNull()?.isNotEmpty() == true) return first.getOrThrow()
        // A stale logged-in session can make public lists come back empty or
        // rejected while the same list loads anonymously; always retry anon.
        val anon = runCatching { browseTracksOnce(browseId, anonymous = true) }
        if (anon.getOrNull()?.isNotEmpty() == true) return anon.getOrThrow()
        first.exceptionOrNull()?.let { throw it }
        anon.exceptionOrNull()?.let { throw it }
        return emptyList()
    }

    fun playlistTracks(playlistId: String): List<NeteaseTrack> {
        val errors = mutableListOf<String>()
        val routes: List<() -> List<NeteaseTrack>> = listOf(
            { browseTracks("VL$playlistId") },
            { webClientPlaylistTracks(playlistId) },
            { playlistPageTracks(playlistId) }
        )
        for (route in routes) {
            val result = runCatching { route() }
            if (result.getOrNull()?.isNotEmpty() == true) return result.getOrThrow()
            result.exceptionOrNull()?.message?.let { errors.add(it) }
        }
        if (errors.isNotEmpty()) throw IOException(errors.distinct().joinToString("；"))
        return emptyList()
    }

    fun fetchSong(videoId: String): NeteaseTrack? = runCatching {
        val url = "https://www.youtube.com/oembed?url=" +
            java.net.URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8") +
            "&format=json"
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.setRequestProperty("User-Agent", UA)
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        val root = JSONObject(text)
        val title = root.optString("title").takeIf { it.isNotBlank() } ?: return@runCatching null
        NeteaseTrack(
            id = videoId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = title,
            artists = root.optString("author_name"),
            album = "",
            coverUrl = root.optString("thumbnail_url")
                .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            durationMs = 0L,
            source = "youtube",
            extraId = videoId
        )
    }.getOrNull()

    fun libraryPlaylists(): List<NeteasePlaylist> {
        val root = browse("FEmusic_liked_playlists")
        val items = mutableListOf<JSONObject>()
        collect(root, "musicTwoRowItemRenderer", items)
        return items.mapNotNull { item ->
            val browseId = item.path("navigationEndpoint", "browseEndpoint", "browseId")
                .takeIf { it.startsWith("VL") } ?: return@mapNotNull null
            val title = runsText(item.pathObj("title")?.optJSONArray("runs"))
                .takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val thumbs = item.pathObj("thumbnailRenderer", "musicThumbnailRenderer", "thumbnail")
                ?.optJSONArray("thumbnails")
            NeteasePlaylist(
                id = browseId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
                name = title,
                coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")?.let { bigThumb(it) }.orEmpty(),
                trackCount = 0,
                playCount = 0,
                source = "youtube",
                extraId = browseId.removePrefix("VL")
            )
        }.distinctBy { it.extraId }
    }

    private fun twoRowPlaylist(item: JSONObject): NeteasePlaylist? {
        val browseId = item.path("navigationEndpoint", "browseEndpoint", "browseId")
        val playlistId = item.path("navigationEndpoint", "watchEndpoint", "playlistId")
            .ifBlank { item.path("navigationEndpoint", "watchPlaylistEndpoint", "playlistId") }
        val extraId = when {
            browseId.startsWith("VL") -> browseId.removePrefix("VL")
            playlistId.isNotBlank() -> playlistId
            else -> return null
        }
        val title = runsText(item.pathObj("title")?.optJSONArray("runs"))
            .takeIf { it.isNotBlank() } ?: return null
        val subtitle = runsText(item.pathObj("subtitle")?.optJSONArray("runs"))
        val trackCount = Regex("""(\d+)\s*(?:首|songs)""").find(subtitle)
            ?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val thumbs = item.pathObj("thumbnailRenderer", "musicThumbnailRenderer", "thumbnail")
            ?.optJSONArray("thumbnails")
        return NeteasePlaylist(
            id = extraId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = title,
            coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")
                ?.let { bigThumb(it) }.orEmpty(),
            trackCount = trackCount,
            playCount = 0,
            source = "youtube",
            extraId = extraId
        )
    }

    private fun responsivePlaylist(row: JSONObject): NeteasePlaylist? {
        val browseId = row.path("navigationEndpoint", "browseEndpoint", "browseId")
            .takeIf { it.startsWith("VL") } ?: return null
        val columns = row.optJSONArray("flexColumns") ?: return null
        val title = columns.optJSONObject(0)
            ?.pathObj("musicResponsiveListItemFlexColumnRenderer", "text")
            ?.optJSONArray("runs")?.objects()?.firstOrNull()?.optString("text")
            ?.takeIf { it.isNotBlank() } ?: return null
        val thumbs = row.pathObj("thumbnail", "musicThumbnailRenderer", "thumbnail")
            ?.optJSONArray("thumbnails")
        return NeteasePlaylist(
            id = browseId.hashCode().toLong().let { if (it <= 0) -it + 1 else it },
            name = title,
            coverUrl = thumbs?.objects()?.lastOrNull()?.optString("url")
                ?.let { bigThumb(it) }.orEmpty(),
            trackCount = 0,
            playCount = 0,
            source = "youtube",
            extraId = browseId.removePrefix("VL")
        )
    }

    private fun shelfSections(
        root: JSONObject,
        limit: Int
    ): List<Pair<String, List<NeteasePlaylist>>> {
        val shelves = mutableListOf<JSONObject>()
        collect(root, "musicCarouselShelfRenderer", shelves)
        collect(root, "musicImmersiveCarouselShelfRenderer", shelves)
        val out = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        for (shelf in shelves) {
            val title = runsText(
                shelf.pathObj("header", "musicCarouselShelfBasicHeaderRenderer", "title")
                    ?.optJSONArray("runs")
            )
            val contents = shelf.optJSONArray("contents")?.objects().orEmpty()
            val list = contents.mapNotNull { content ->
                content.obj("musicTwoRowItemRenderer")?.let { twoRowPlaylist(it) }
            }.distinctBy { it.extraId }
            if (title.isNotBlank() && list.isNotEmpty()) {
                out.add(title to list.take(20))
            }
            if (out.size >= limit) break
        }
        return out
    }

    fun homeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val root = browse("FEmusic_charts")
            val entries = mutableListOf<NeteasePlaylist>()
            val rows = mutableListOf<JSONObject>()
            collect(root, "musicResponsiveListItemRenderer", rows)
            val songs = rows.mapNotNull { parseSong(it) }.distinctBy { it.extraId }
            if (songs.isNotEmpty()) {
                entries.add(
                    NeteasePlaylist(
                        id = "hub:charts".hashCode().toLong()
                            .let { if (it <= 0) -it + 1 else it },
                        name = "热门歌曲榜",
                        coverUrl = songs.first().coverUrl,
                        trackCount = songs.size,
                        playCount = 0,
                        source = "youtube",
                        extraId = "hub:charts"
                    )
                )
            }
            val twoRows = mutableListOf<JSONObject>()
            collect(root, "musicTwoRowItemRenderer", twoRows)
            entries.addAll(twoRows.mapNotNull { twoRowPlaylist(it) })
            entries.addAll(rows.mapNotNull { responsivePlaylist(it) })
            val list = entries.distinctBy { it.extraId }.take(20)
            if (list.isNotEmpty()) sections.add("排行榜" to list)
        }
        runCatching {
            sections.addAll(shelfSections(browse("FEmusic_explore"), 4))
        }
        runCatching {
            val root = browse("FEmusic_moods_and_genres")
            val buttons = mutableListOf<JSONObject>()
            collect(root, "musicNavigationButtonRenderer", buttons)
            var added = 0
            for (button in buttons) {
                if (added >= 4) break
                val title = runsText(button.pathObj("buttonText")?.optJSONArray("runs"))
                val endpoint = button.pathObj("clickCommand", "browseEndpoint")
                val browseId = endpoint?.optString("browseId").orEmpty()
                if (title.isNotBlank() && browseId.isNotBlank()) {
                    val params = endpoint?.optString("params")?.takeIf { it.isNotBlank() }
                    runCatching {
                        val page = browse(browseId, null, params)
                        val twoRows = mutableListOf<JSONObject>()
                        collect(page, "musicTwoRowItemRenderer", twoRows)
                        var list = twoRows.mapNotNull { twoRowPlaylist(it) }
                            .distinctBy { it.extraId }
                        if (list.isEmpty()) {
                            list = shelfSections(page, 10)
                                .flatMap { it.second }.distinctBy { it.extraId }
                        }
                        if (list.isNotEmpty()) {
                            sections.add(title to list.take(20))
                            added++
                        }
                    }
                }
            }
        }
        runCatching {
            sections.addAll(shelfSections(browse("FEmusic_home"), 4))
        }
        runCatching {
            val list = libraryPlaylists()
            if (list.isNotEmpty()) sections.add("我的歌单" to list)
        }
        return sections.take(14)
    }

    fun hubTracks(extraId: String): List<NeteaseTrack> = runCatching {
        when (extraId) {
            "hub:charts", "hub:charts-songs" -> {
                val root = browse("FEmusic_charts")
                val rows = mutableListOf<JSONObject>()
                collect(root, "musicResponsiveListItemRenderer", rows)
                rows.mapNotNull { parseSong(it) }.distinctBy { it.extraId }
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
}

object WebPlayer {
    private val main = Handler(Looper.getMainLooper())
    private var appleView: WebView? = null
    private var youtubeView: WebView? = null
    private var spotifyView: WebView? = null
    private var appleReady = false
    private var pendingApple: Pair<String, Long>? = null
    private var spotifyDeviceId: String = ""
    private var pendingSpotify: Pair<String, Long>? = null
    private var spotifyGeneration = 0
    private var wantPlaying = false

    var activeSource: String = ""
        private set
    var activeId: String = ""
        private set
    var onState: ((paused: Boolean, positionMs: Long, durationMs: Long) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onEnded: (() -> Unit)? = null

    private fun trusted(url: String?, host: String): Boolean = runCatching {
        val uri = java.net.URI(url ?: return false)
        uri.scheme == "https" && uri.host == host
    }.getOrDefault(false)

    fun play(context: Context, source: String, id: String, positionMs: Long) {
        activeSource = source
        activeId = id
        wantPlaying = true
        spotifyGeneration++
        main.post {
            if (source == "spotify") {
                pendingApple = null
                pauseApple()
                pauseYoutube()
                val view = spotifyView ?: createSpotify(context.applicationContext)
                pendingSpotify = id to positionMs.coerceAtLeast(0)
                if (spotifyDeviceId.isNotBlank()) startSpotifyTrack(context.applicationContext)
                else view.evaluateJavascript("window.startSpotify && window.startSpotify()", null)
            } else if (source == "apple") {
                pendingSpotify = null
                pauseYoutube()
                pauseSpotify()
                val view = appleView ?: createApple(context.applicationContext)
                pendingApple = id to positionMs.coerceAtLeast(0)
                if (appleReady) {
                    pendingApple = null
                    view.evaluateJavascript(
                        "window.zyam && zyam.play(${JSONObject.quote(id)}, ${positionMs.coerceAtLeast(0)})",
                        null
                    )
                }
            } else if (source == "youtube") {
                pendingApple = null
                pendingSpotify = null
                pauseApple()
                pauseSpotify()
                val view = youtubeView ?: createYoutube(context.applicationContext)
                val safeId = id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
                youtubeWantedMs = positionMs.coerceAtLeast(0)
                view.loadUrl("https://music.youtube.com/watch?v=$safeId")
            }
        }
    }

    private var youtubeWantedMs: Long = 0L

    fun pause() {
        wantPlaying = false
        spotifyGeneration++
        main.post {
            pauseApple()
            pauseYoutube()
            pauseSpotify()
        }
    }

    fun resume(context: Context, source: String, id: String, positionMs: Long) {
        if (activeSource != source || activeId != id) {
            play(context, source, id, positionMs)
            return
        }
        wantPlaying = true
        main.post {
            if (source == "apple") {
                val pending = pendingApple
                if (pending != null && appleReady) {
                    pendingApple = null
                    appleView?.evaluateJavascript(
                        "window.zyam && zyam.play(${JSONObject.quote(pending.first)}, ${positionMs.coerceAtLeast(0)})",
                        null
                    )
                } else if (pending == null) {
                    appleView?.evaluateJavascript(
                        "window.zyam && zyam.resume(${JSONObject.quote(id)}, ${positionMs.coerceAtLeast(0)})",
                        null
                    )
                }
            } else if (source == "spotify") {
                if (pendingSpotify != null) {
                    pendingSpotify = id to positionMs.coerceAtLeast(0)
                    if (spotifyDeviceId.isNotBlank()) startSpotifyTrack(context.applicationContext)
                    else spotifyView?.evaluateJavascript("window.startSpotify && window.startSpotify()", null)
                } else {
                    spotifyView?.evaluateJavascript("window.zysp && zysp.resume()", null)
                }
            } else {
                youtubeWantedMs = positionMs.coerceAtLeast(0)
                youtubeView?.evaluateJavascript(
                    "window.zyyt && zyyt.resume(${positionMs.coerceAtLeast(0)})",
                    null
                )
            }
        }
    }

    fun seek(positionMs: Long) {
        pendingApple?.let { pendingApple = it.first to positionMs.coerceAtLeast(0) }
        pendingSpotify?.let { pendingSpotify = it.first to positionMs.coerceAtLeast(0) }
        main.post {
            if (activeSource == "apple") {
                appleView?.evaluateJavascript("window.zyam && zyam.seek(${positionMs.coerceAtLeast(0)})", null)
            } else if (activeSource == "spotify") {
                spotifyView?.evaluateJavascript("window.zysp && zysp.seek(${positionMs.coerceAtLeast(0)})", null)
            } else {
                youtubeWantedMs = positionMs.coerceAtLeast(0)
                youtubeView?.evaluateJavascript("window.zyyt && zyyt.seek(${positionMs.coerceAtLeast(0)})", null)
            }
        }
    }

    fun stop() {
        wantPlaying = false
        spotifyGeneration++
        pendingApple = null
        pendingSpotify = null
        main.post {
            pauseApple()
            pauseYoutube()
            pauseSpotify()
        }
        activeSource = ""
        activeId = ""
    }

    private fun pauseApple() {
        appleView?.evaluateJavascript("window.zyam && zyam.pause()", null)
    }

    private fun pauseYoutube() {
        youtubeView?.evaluateJavascript("window.zyyt && zyyt.pause()", null)
    }

    private fun pauseSpotify() {
        spotifyView?.evaluateJavascript("window.zysp && zysp.pause()", null)
    }

    private fun startSpotifyTrack(context: Context) {
        if (!wantPlaying || activeSource != "spotify") return
        val pending = pendingSpotify ?: return
        val device = spotifyDeviceId
        if (device.isBlank()) return
        val generation = ++spotifyGeneration
        Thread {
            val result = runCatching {
                Spotify.playOnDevice(context, device, pending.first, pending.second)
            }
            if (result.isSuccess &&
                (generation != spotifyGeneration || !wantPlaying || activeSource != "spotify")
            ) {
                Spotify.pauseOnDevice(context, device)
            }
            main.post {
                if (generation != spotifyGeneration || activeSource != "spotify") return@post
                if (result.isSuccess) {
                    if (wantPlaying && pendingSpotify == pending) pendingSpotify = null
                    return@post
                }
                result.onFailure { e ->
                    if (e is Spotify.DeviceUnavailable) {
                        spotifyDeviceId = ""
                        spotifyView?.destroy()
                        spotifyView = null
                        createSpotify(context)
                    } else {
                        onError?.invoke(e.message ?: "Spotify 播放失败")
                    }
                }
            }
        }.start()
    }

    @SuppressLint("JavascriptInterface")
    private fun createSpotify(context: Context): WebView {
        val view = baseView(context, YouTubeMusic.UA)
        view.addJavascriptInterface(object {
            @JavascriptInterface
            fun onReady(deviceId: String) {
                main.post {
                    if (spotifyView !== view) return@post
                    spotifyDeviceId = deviceId
                    if (activeSource == "spotify") startSpotifyTrack(context)
                }
            }

            @JavascriptInterface
            fun onState(paused: Boolean, position: Double, duration: Double, trackId: String, ended: Boolean) {
                main.post {
                    if (spotifyView !== view || activeSource != "spotify") return@post
                    if (!wantPlaying && !paused && !ended) {
                        pauseSpotify()
                        onState?.invoke(true, position.toLong(), duration.toLong())
                    } else if (ended) onEnded?.invoke()
                    else onState?.invoke(paused, position.toLong(), duration.toLong())
                }
            }

            @JavascriptInterface
            fun onError(kind: String) {
                main.post {
                    if (spotifyView !== view || activeSource != "spotify") return@post
                    onError?.invoke(
                        when (kind) {
                            "account_error" -> "Spotify 播放需要 Premium 账号"
                            "authentication_error" -> "Spotify 登录已失效，请在设置-音源重新登录"
                            "initialization_error" -> "当前 WebView 不支持 Spotify 播放"
                            "autoplay_failed" -> "Spotify 自动播放被拦截，请再点一次播放"
                            "connect" -> "Spotify 播放器连接失败，请检查网络后重试"
                            else -> "Spotify 播放失败（$kind）"
                        }
                    )
                }
            }

            @JavascriptInterface
            fun requestToken() {
                Thread {
                    val token = runCatching { Spotify.accessToken(context) }.getOrNull()
                    main.post {
                        if (spotifyView !== view) return@post
                        if (token.isNullOrBlank()) {
                            if (activeSource == "spotify") {
                                onError?.invoke("Spotify 登录已失效，请在设置-音源重新登录")
                            }
                        } else {
                            view.evaluateJavascript(
                                "window.zyspToken && zyspToken(${JSONObject.quote(token)})", null
                            )
                        }
                    }
                }.start()
            }
        }, "ZySpotify")
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.isForMainFrame

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript("window.startSpotify && window.startSpotify()", null)
            }

            override fun onRenderProcessGone(
                view: WebView,
                detail: android.webkit.RenderProcessGoneDetail
            ): Boolean {
                if (spotifyView === view) {
                    spotifyView = null
                    spotifyDeviceId = ""
                    if (activeSource == "spotify") onError?.invoke("Spotify 播放进程已退出，请重试")
                }
                view.destroy()
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                val media = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                val origin = request.origin?.toString().orEmpty()
                if (media in request.resources &&
                    (origin.startsWith("https://sdk.scdn.co") || origin.startsWith("https://open.spotify.com") ||
                        origin.startsWith("https://zymusic.cv"))
                ) {
                    request.grant(arrayOf(media))
                } else {
                    request.deny()
                }
            }
        }
        spotifyView = view
        view.loadDataWithBaseURL("https://zymusic.cv/", SPOTIFY_PAGE, "text/html", "utf-8", null)
        return view
    }

    private val SPOTIFY_PAGE = """
        <!DOCTYPE html><html><head><meta charset="utf-8"></head><body>
        <script>
        var tokenCallbacks = [];
        window.zyspToken = function (t) {
          var cbs = tokenCallbacks; tokenCallbacks = [];
          cbs.forEach(function (cb) { cb(t); });
        };
        var booted = false, sdkStarted = false;
        window.startSpotify = function () {
          if (booted) return;
          booted = true;
          var sdk = document.createElement('script');
          sdk.onerror = function () { ZySpotify.onError('connect'); };
          sdk.src = 'https://sdk.scdn.co/spotify-player.js';
          document.head.appendChild(sdk);
        };
        window.onSpotifyWebPlaybackSDKReady = function () {
          if (sdkStarted) return;
          sdkStarted = true;
          try {
            var player = new Spotify.Player({
              name: 'ZYMusic',
              volume: 1.0,
              getOAuthToken: function (cb) { tokenCallbacks.push(cb); ZySpotify.requestToken(); }
            });
            var wasPlaying = false, lastPos = 0, lastDur = 0;
            function report(s) {
              if (!s) return;
              var t = s.track_window && s.track_window.current_track;
              var ended = wasPlaying && s.paused && s.position === 0 && lastDur > 0 && lastPos >= lastDur - 1500;
              if (!s.paused) wasPlaying = true;
              lastPos = s.position; lastDur = s.duration;
              ZySpotify.onState(s.paused, s.position, s.duration,
                (t && (t.linked_from && t.linked_from.id || t.id)) || '', !!ended);
              if (ended) wasPlaying = false;
            }
            window.zysp = {
              pause: function () { player.pause(); },
              resume: function () { player.resume(); },
              seek: function (ms) { player.seek(ms); }
            };
            player.addListener('ready', function (e) { ZySpotify.onReady(e.device_id); });
            player.addListener('not_ready', function (e) { ZySpotify.onError('connect'); });
            ['initialization_error', 'authentication_error', 'account_error', 'playback_error', 'autoplay_failed']
              .forEach(function (k) { player.addListener(k, function (e) { ZySpotify.onError(k); }); });
            player.addListener('player_state_changed', report);
            setInterval(function () {
              player.getCurrentState().then(report).catch(function () {});
            }, 1000);
            if (player.activateElement) player.activateElement();
            player.connect().then(function (ok) {
              if (!ok) ZySpotify.onError('connect');
            }).catch(function (e) { ZySpotify.onError('connect'); });
          } catch (e) { ZySpotify.onError('initialization_error'); }
        };
        </script>
        </body></html>
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    private fun baseView(context: Context, ua: String): WebView = WebView(context).apply {
        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        layout(0, 0, 1280, 800)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.userAgentString = ua
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        resumeTimers()
        onResume()
    }

    @SuppressLint("JavascriptInterface")
    private fun createApple(context: Context): WebView {
        val view = baseView(context, AppleMusic.UA)
        view.addJavascriptInterface(object {
            @JavascriptInterface
            fun onReady(authorized: Boolean, storefront: String) {
                main.post {
                    if (!trusted(view.url, "music.apple.com")) return@post
                    AppleMusic.saveStorefront(context, storefront)
                    if (!authorized) {
                        onError?.invoke("Apple Music 登录已失效，请在设置-音源重新登录")
                        return@post
                    }
                    appleReady = true
                    val pending = pendingApple
                    if (pending != null && activeSource == "apple" && wantPlaying) {
                        pendingApple = null
                        view.evaluateJavascript(
                            "window.zyam && zyam.play(${JSONObject.quote(pending.first)}, ${pending.second})",
                            null
                        )
                    }
                }
            }

            @JavascriptInterface
            fun onState(paused: Boolean, position: Double, duration: Double, trackId: String, ended: Boolean) {
                main.post {
                    if (!trusted(view.url, "music.apple.com")) return@post
                    if (activeSource != "apple") return@post
                    if (!wantPlaying && !paused && !ended) {
                        pauseApple()
                        onState?.invoke(true, position.toLong(), duration.toLong())
                    } else if (ended) onEnded?.invoke()
                    else onState?.invoke(paused, position.toLong(), duration.toLong())
                }
            }

            @JavascriptInterface
            fun onError(message: String) {
                main.post {
                    if (!trusted(view.url, "music.apple.com")) return@post
                    if (activeSource != "apple") return@post
                    onError?.invoke(
                        when {
                            message.contains("SUBSCRIPTION", true) ->
                                "Apple Music 需要有效订阅才能播放"
                            message.contains("AUTHORIZ", true) ->
                                "Apple Music 登录已失效，请在设置-音源重新登录"
                            message.contains("MEDIA_KEY", true) || message.contains("DRM", true) ->
                                "当前 WebView 不支持 Apple Music DRM 播放"
                            else -> "Apple Music 播放失败（$message）"
                        }
                    )
                }
            }
        }, "ZyApple")
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.isForMainFrame && !trusted(request.url.toString(), "music.apple.com")

            override fun onPageFinished(view: WebView, url: String) {
                if (trusted(url, "music.apple.com")) {
                    view.evaluateJavascript(APPLE_CONTROL, null)
                }
            }

            override fun onRenderProcessGone(
                view: WebView,
                detail: android.webkit.RenderProcessGoneDetail
            ): Boolean {
                if (appleView === view) {
                    appleView = null
                    appleReady = false
                    if (activeSource == "apple") onError?.invoke("Apple Music 播放进程已退出，请重试")
                }
                view.destroy()
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                val media = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                if (media in request.resources && trusted(view.url, "music.apple.com")) {
                    request.grant(arrayOf(media))
                } else {
                    request.deny()
                }
            }
        }
        appleView = view
        view.loadUrl("https://music.apple.com/${AppleMusic.storefront(context)}/browse")
        return view
    }

    @SuppressLint("JavascriptInterface")
    private fun createYoutube(context: Context): WebView {
        val view = baseView(context, YouTubeMusic.UA)
        view.addJavascriptInterface(object {
            @JavascriptInterface
            fun onState(paused: Boolean, position: Double, duration: Double, trackId: String, ended: Boolean) {
                main.post {
                    if (!trusted(view.url, "music.youtube.com")) return@post
                    if (activeSource != "youtube") return@post
                    if (!wantPlaying && !paused && !ended) {
                        pauseYoutube()
                        onState?.invoke(true, position.toLong(), duration.toLong())
                    } else if (ended) onEnded?.invoke()
                    else onState?.invoke(paused, position.toLong(), duration.toLong())
                }
            }

            @JavascriptInterface
            fun onError(message: String) {
                main.post {
                    if (!trusted(view.url, "music.youtube.com")) return@post
                    if (activeSource != "youtube") return@post
                    onError?.invoke("YouTube Music 播放失败（$message）")
                }
            }
        }, "ZyYouTube")
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                if (trusted(url, "music.youtube.com")) {
                    val want = activeId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
                    view.evaluateJavascript(
                        "window.zyytWant = {id: '$want', ms: $youtubeWantedMs, play: $wantPlaying};",
                        null
                    )
                    view.evaluateJavascript(YOUTUBE_CONTROL, null)
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: android.webkit.WebResourceError
            ) {
                if (request.isForMainFrame && activeSource == "youtube") {
                    onError?.invoke("YouTube Music 连接失败，请检查网络后重试")
                }
            }

            override fun onRenderProcessGone(
                view: WebView,
                detail: android.webkit.RenderProcessGoneDetail
            ): Boolean {
                if (youtubeView === view) {
                    youtubeView = null
                    if (activeSource == "youtube") onError?.invoke("YouTube Music 播放进程已退出，请重试")
                }
                view.destroy()
                return true
            }
        }
        view.webChromeClient = WebChromeClient()
        youtubeView = view
        return view
    }

    private val APPLE_CONTROL = """
        (function () {
          if (window.zyamInstalled) return;
          window.zyamInstalled = true;
          function err(e) { ZyApple.onError(String((e && (e.errorCode || e.name || e.message)) || e)); }
          function report() {
            try {
              var m = MusicKit.getInstance();
              var it = m.nowPlayingItem;
              var ended = !m.isPlaying && m.currentPlaybackDuration > 0 &&
                m.currentPlaybackTime >= m.currentPlaybackDuration - 0.6 && window.zyamWasPlaying;
              if (m.isPlaying) window.zyamWasPlaying = true;
              ZyApple.onState(!m.isPlaying, (m.currentPlaybackTime || 0) * 1000,
                (m.currentPlaybackDuration || 0) * 1000,
                (it && (it.id || (it.container && it.container.id))) || '', !!ended);
              if (ended) window.zyamWasPlaying = false;
            } catch (e) {}
          }
          var tries = 0;
          var timer = setInterval(function () {
            tries++;
            var m = null;
            try { m = window.MusicKit && MusicKit.getInstance && MusicKit.getInstance(); } catch (e) {}
            if (!m) {
              if (tries > 160) { clearInterval(timer); ZyApple.onReady(false, ''); }
              return;
            }
            clearInterval(timer);
            try { m.volume = 1; } catch (e) {}
            ['playbackStateDidChange', 'nowPlayingItemDidChange', 'playbackDurationDidChange'].forEach(function (k) {
              try { m.addEventListener(k, report); } catch (e) {}
            });
            setInterval(report, 500);
            var generation = 0;
            var queue = Promise.resolve();
            window.zyam = {
              play: async function (id, ms) {
                var serial = ++generation;
                window.zyamWasPlaying = false;
                try {
                  queue = queue.catch(function () {}).then(function () {
                    if (serial === generation) return m.setQueue({ song: id, startPlaying: false });
                  });
                  await queue;
                  if (serial !== generation) return;
                  if (ms > 1500) { try { await m.seekToTime(ms / 1000); } catch (e) {} }
                  if (serial !== generation) return;
                  await m.play();
                  report();
                } catch (e) { if (serial === generation) err(e); }
              },
              pause: function () { generation++; try { m.pause(); } catch (e) {} },
              resume: function (id, ms) {
                if (!m.nowPlayingItem || String(m.nowPlayingItem.id) !== id) return this.play(id, ms);
                try { m.play().catch(err); } catch (e) { err(e); }
              },
              seek: function (ms) { try { m.seekToTime(ms / 1000); } catch (e) {} },
              stop: function () { generation++; try { m.stop(); } catch (e) {} }
            };
            ZyApple.onReady(!!m.isAuthorized, m.storefrontId || '');
          }, 250);
        })();
    """.trimIndent()

    private val YOUTUBE_CONTROL = """
        (function () {
          if (window.zyytInstalled) return;
          window.zyytInstalled = true;
          function vid() { return document.querySelector('video'); }
          function mp() { var p = document.getElementById('movie_player'); return (p && p.seekTo && p.playVideo) ? p : null; }
          function seekTo(ms) { var p = mp(); if (p) p.seekTo(ms / 1000, true); else { var v = vid(); if (v) v.currentTime = ms / 1000; } }
          function playIt() { var p = mp(); if (p) p.playVideo(); else { var v = vid(); if (v) v.play().catch(function () {}); } }
          function pauseIt() { var p = mp(); if (p) p.pauseVideo(); else { var v = vid(); if (v) v.pause(); } }
          function dead() { var v = vid(); return !v || (!v.src && v.readyState === 0); }
          function reopen() { var w = window.zyytWant; var id = (w && w.id) || curId(); if (id) location.href = 'https://music.youtube.com/watch?v=' + id; }
          function curId() { try { return new URLSearchParams(location.search).get('v') || ''; } catch (e) { return ''; } }
          function ad() { return !!document.querySelector('.ad-showing, .ad-interrupting'); }
          var applied = null;
          var wasPlaying = false;
          function tick() {
            var v = vid();
            if (!v) return;
            if (ad()) {
              v.muted = true;
              try { if (isFinite(v.duration) && v.duration > 0) v.currentTime = v.duration; } catch (e) {}
              var skip = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern');
              if (skip) skip.click();
              return;
            }
            v.muted = false;
            var w = window.zyytWant;
            var id = curId();
            if (w && w.id && id && id !== w.id) { if (!v.paused) pauseIt(); return; }
            if (w && applied !== w && v.readyState >= 1) {
              applied = w;
              if (w.ms > 1500) seekTo(w.ms);
              if (w.play) playIt(); else pauseIt();
            }
            if (w && !w.play && !v.paused) pauseIt();
            if (!v.paused) wasPlaying = true;
            var ended = wasPlaying && v.ended;
            ZyYouTube.onState(v.paused, (v.currentTime || 0) * 1000,
              (isFinite(v.duration) ? v.duration : 0) * 1000, id, !!ended);
            if (ended) wasPlaying = false;
          }
          setInterval(tick, 500);
          window.zyyt = {
            pause: function () { if (window.zyytWant) window.zyytWant.play = false; pauseIt(); },
            resume: function (ms) {
              if (window.zyytWant) { window.zyytWant.play = true; window.zyytWant.ms = ms; }
              if (dead()) reopen(); else playIt();
            },
            seek: function (ms) { if (window.zyytWant) window.zyytWant.ms = ms; if (!dead()) seekTo(ms); }
          };
        })();
    """.trimIndent()
}
