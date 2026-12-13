package com.youyun.zymusic

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class QqSession(val cookie: String, val uin: String, val nickname: String, val avatarUrl: String)

sealed class QqQrState {
    object Waiting : QqQrState()
    object Scanned : QqQrState()
    object Expired : QqQrState()
    data class Success(val session: QqSession) : QqQrState()
    data class Failed(val message: String) : QqQrState()
}

class QqQrTicket(val image: Bitmap, internal val cookies: MutableMap<String, String>)

object QqMusic {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private const val APP_ID = "100497308"
    private const val REDIRECT = "https://y.qq.com/portal/wx_redirect.html?login_type=1&surl=https://y.qq.com/"

    private data class Resp(
        val code: Int,
        val body: String,
        val bytes: ByteArray,
        val setCookies: List<String>,
        val location: String
    )

    private fun request(
        url: String,
        method: String = "GET",
        body: String? = null,
        contentType: String? = null,
        headers: Map<String, String> = emptyMap(),
        followRedirects: Boolean = true
    ): Resp {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.instanceFollowRedirects = followRedirects
        conn.setRequestProperty("User-Agent", UA)
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body != null) {
            conn.doOutput = true
            if (contentType != null) conn.setRequestProperty("Content-Type", contentType)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..399) runCatching { conn.inputStream }.getOrNull() else conn.errorStream
        val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
        val cookies = mutableListOf<String>()
        conn.headerFields.forEach { (key, values) ->
            if (key != null && key.equals("Set-Cookie", ignoreCase = true)) cookies.addAll(values)
        }
        var i = 1
        while (true) {
            val key = conn.getHeaderFieldKey(i) ?: break
            if (key.equals("Set-Cookie", ignoreCase = true)) conn.getHeaderField(i)?.let {
                if (it !in cookies) cookies.add(it)
            }
            i++
        }
        val location = conn.getHeaderField("Location").orEmpty()
        conn.disconnect()
        return Resp(code, String(bytes, Charsets.UTF_8), bytes, cookies, location)
    }

    private val cookieAttrs = setOf("path", "domain", "expires", "max-age", "secure", "httponly", "samesite")

    private fun mergeCookies(target: MutableMap<String, String>, setCookies: List<String>) {
        fun keep(name: String, value: String) {
            if (name.isBlank() || name.lowercase() in cookieAttrs) return
            if (value.isNotBlank() || target[name].isNullOrBlank()) target[name] = value
        }
        val rawCookie = Regex("(?:^|,\\s*)([!#$%&'*+.^_`|~0-9A-Za-z-]+)=([^;,\\r\\n]*)")
        setCookies.forEach { raw ->
            rawCookie.findAll(raw).forEach { match ->
                keep(match.groupValues[1], match.groupValues[2].trim().removeSurrounding("\""))
            }
            val first = raw.substringBefore(';')
            if ('=' in first) keep(first.substringBefore('=').trim(), first.substringAfter('=').trim())
        }
    }

    private fun cookieHeader(cookies: Map<String, String>): String =
        cookies.entries.filter { it.value.isNotBlank() }.sortedBy { it.key }
            .joinToString("; ") { "${it.key}=${it.value}" }

    fun parseCookie(cookie: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        cookie.split(';').forEach { segment ->
            val name = segment.substringBefore('=', "").trim()
            if (name.isNotBlank() && '=' in segment) map[name] = segment.substringAfter('=').trim()
        }
        return map
    }

    private fun hash33(value: String): Int {
        var hash = 0
        value.forEach { hash += (hash shl 5) + it.code }
        return hash and 0x7fffffff
    }

    private fun gtk(pSkey: String): Long {
        var hash = 5381L
        pSkey.forEach { hash += (hash shl 5) + it.code }
        return hash and 0x7fffffffL
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun createQr(): QqQrTicket {
        val t = "%.17f".format(java.util.Locale.US, System.currentTimeMillis() / 1000.0)
        val url = "https://ssl.ptlogin2.qq.com/ptqrshow?appid=716027609&e=2&l=M&s=3&d=72&v=4" +
            "&t=$t&daid=383&pt_3rd_aid=$APP_ID"
        val resp = request(url, headers = mapOf("Referer" to "https://y.qq.com/"))
        if (resp.code !in 200..299 || resp.bytes.isEmpty()) throw IllegalStateException("QQ 二维码创建失败（HTTP ${resp.code}）")
        val cookies = mutableMapOf<String, String>()
        mergeCookies(cookies, resp.setCookies)
        if (cookies["qrsig"].isNullOrBlank()) throw IllegalStateException("QQ 二维码缺少 qrsig，请重试")
        val bitmap = BitmapFactory.decodeByteArray(resp.bytes, 0, resp.bytes.size)
            ?: throw IllegalStateException("QQ 二维码图片解析失败")
        return QqQrTicket(bitmap, cookies)
    }

    fun checkQr(ticket: QqQrTicket): QqQrState {
        val qrsig = ticket.cookies["qrsig"].orEmpty()
        val params = linkedMapOf(
            "u1" to "https://graph.qq.com/oauth2.0/login_jump",
            "ptqrtoken" to hash33(qrsig).toString(),
            "ptredirect" to "0", "h" to "1", "t" to "1", "g" to "1", "from_ui" to "1",
            "ptlang" to "2052", "action" to "0-0-${System.currentTimeMillis()}",
            "js_ver" to "21072115", "js_type" to "1", "login_sig" to "", "pt_uistyle" to "40",
            "aid" to "716027609", "daid" to "383", "pt_3rd_aid" to APP_ID,
            "has_onekey" to "1", "pttype" to "1", "service" to "ptqrlogin", "nodirect" to "0"
        )
        val query = params.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        val resp = runCatching {
            request(
                "https://ssl.ptlogin2.qq.com/ptqrlogin?$query",
                headers = mapOf("Referer" to "https://xui.ptlogin2.qq.com/", "Cookie" to cookieHeader(ticket.cookies))
            )
        }.getOrElse { return QqQrState.Failed("QQ 登录轮询失败：${it.message}") }
        mergeCookies(ticket.cookies, resp.setCookies)
        val values = Regex("'([^']*)'").findAll(resp.body).map { it.groupValues[1] }.toList()
        if (values.size < 5) return QqQrState.Failed("QQ 登录状态返回格式异常")
        return when (values[0]) {
            "65" -> QqQrState.Expired
            "66" -> QqQrState.Waiting
            "67" -> QqQrState.Scanned
            "0" -> runCatching { QqQrState.Success(completeLogin(values[2], ticket.cookies.toMutableMap())) }
                .getOrElse { QqQrState.Failed(it.message ?: "QQ 音乐授权交换失败，请刷新二维码重试") }
            else -> QqQrState.Failed(values[4].ifBlank { "QQ 登录失败（${values[0]}）" })
        }
    }

    private fun queryParam(url: String, name: String): String {
        val query = url.substringAfter('?', "")
        query.split('&').forEach { pair ->
            if (pair.substringBefore('=') == name) {
                return java.net.URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
            }
        }
        return ""
    }

    private fun completeLogin(rawCallbackUrl: String, cookies: MutableMap<String, String>): QqSession {
        val callbackUrl = rawCallbackUrl.replace("&amp;", "&").trim()
        val uin = queryParam(callbackUrl, "uin")
        val ptsigx = queryParam(callbackUrl, "ptsigx")
        if (uin.isBlank() || ptsigx.isBlank()) throw IllegalStateException("QQ 授权完成，但回调缺少 uin/ptsigx，请刷新二维码重试")
        if (!callbackUrl.startsWith("https://ssl.ptlogin2.graph.qq.com/check_sig")) {
            throw IllegalStateException("QQ 授权回调地址无效，请刷新二维码重试")
        }
        var checkUrl = callbackUrl
        var checkCode = 0
        var hops = 0
        val seenCookieNames = sortedSetOf<String>()
        while (hops < 6) {
            val checkResp = request(
                checkUrl,
                headers = mapOf("Referer" to "https://xui.ptlogin2.qq.com/", "Cookie" to cookieHeader(cookies)),
                followRedirects = false
            )
            checkCode = checkResp.code
            val before = cookies.keys.toSet()
            mergeCookies(cookies, checkResp.setCookies)
            seenCookieNames.addAll(cookies.keys - before)
            if (cookies["p_skey"]?.isNotBlank() == true) break
            val location = checkResp.location
            if (checkResp.code !in 300..399 || location.isBlank()) break
            val next = runCatching { URL(URL(checkUrl), location).toString() }.getOrNull() ?: break
            if (!next.startsWith("https://") || !next.contains(".qq.com")) break
            checkUrl = next
            hops++
        }
        if (checkCode !in 200..399) throw IllegalStateException("QQ check_sig 失败（HTTP $checkCode）")
        val pSkey = cookies["p_skey"]?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "QQ 授权完成，但未返回 p_skey（check_sig HTTP $checkCode，跟随 $hops 跳，收到 cookie: " +
                    (seenCookieNames.joinToString(",").ifBlank { "无" }) + "），请刷新二维码重试"
            )
        val gTk = gtk(pSkey)
        val form = linkedMapOf(
            "response_type" to "code",
            "client_id" to APP_ID,
            "redirect_uri" to REDIRECT,
            "scope" to "get_user_info,get_app_friends",
            "state" to "state",
            "switch" to "",
            "from_ptlogin" to "1",
            "src" to "1",
            "update_auth" to "1",
            "openapi" to "1010_1030",
            "g_tk" to gTk.toString(),
            "auth_time" to System.currentTimeMillis().toString(),
            "ui" to UUID.randomUUID().toString()
        )
        val authResp = request(
            "https://graph.qq.com/oauth2.0/authorize",
            method = "POST",
            body = form.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" },
            contentType = "application/x-www-form-urlencoded",
            headers = mapOf(
                "Referer" to "https://graph.qq.com/oauth2.0/login_jump",
                "Origin" to "https://graph.qq.com",
                "Cookie" to cookieHeader(cookies)
            ),
            followRedirects = false
        )
        mergeCookies(cookies, authResp.setCookies)
        if (authResp.code !in 300..399 || authResp.location.isBlank()) {
            throw IllegalStateException("QQ OAuth 授权未返回跳转地址（HTTP ${authResp.code}）")
        }
        val code = queryParam(authResp.location, "code")
        if (code.isBlank()) throw IllegalStateException("QQ OAuth 授权完成，但未返回 code")
        val payload = JSONObject()
            .put(
                "comm", JSONObject()
                    .put("tmeAppID", "qqmusic").put("tmeLoginType", 2).put("g_tk", gTk)
                    .put("platform", "yqq").put("ct", 24).put("cv", 0)
            )
            .put(
                "req", JSONObject()
                    .put("module", "QQConnectLogin.LoginServer")
                    .put("method", "QQLogin")
                    .put("param", JSONObject().put("code", code))
            )
            .toString()
        cookies["login_type"] = "1"
        cookies["tmeLoginType"] = "2"
        var lastError = "QQ 音乐播放票据交换失败"
        for (endpoint in listOf(
            "https://u.y.qq.com/cgi-bin/musicu.fcg",
            "https://szu.y.qq.com/cgi-bin/musicu.fcg",
            "https://shu.y.qq.com/cgi-bin/musicu.fcg"
        )) {
            val resp = runCatching {
                request(
                    endpoint, method = "POST", body = payload,
                    contentType = "application/x-www-form-urlencoded",
                    headers = mapOf(
                        "Referer" to REDIRECT, "Origin" to "https://y.qq.com",
                        "Accept" to "application/json, text/plain, */*",
                        "Cookie" to cookieHeader(cookies)
                    )
                )
            }.getOrElse { lastError = it.message ?: lastError; continue }
            mergeCookies(cookies, resp.setCookies)
            val root = runCatching { JSONObject(resp.body) }.getOrNull()
            if (root == null) { lastError = "QQ 登录接口返回格式异常"; continue }
            val req = root.optJSONObject("req")
            if (root.optInt("code") != 0 || (req?.optInt("code") ?: 0) != 0) {
                lastError = req?.optString("message")?.ifBlank { null }
                    ?: req?.optString("msg")?.ifBlank { null }
                    ?: "QQ 登录接口拒绝了这次授权"
                continue
            }
            val data = req?.optJSONObject("data") ?: JSONObject()
            absorbLoginData(cookies, data)
            val musicUin = cookies["qqmusic_uin"].orEmpty().ifBlank { uin }
            val musicKey = cookies["qqmusic_key"].orEmpty()
            if (musicKey.isBlank()) { lastError = "QQ 登录成功但没拿到 qqmusic_key，会员播放不可用"; continue }
            cookies["qqmusic_uin"] = musicUin
            return QqSession(
                cookie = cookieHeader(cookies),
                uin = musicUin,
                nickname = cookies["nickname"].orEmpty().ifBlank { "QQ 音乐用户" },
                avatarUrl = cookies["qqmusic_avatar"].orEmpty()
            )
        }
        throw IllegalStateException(lastError)
    }

    private fun absorbLoginData(cookies: MutableMap<String, String>, data: JSONObject) {
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = data.opt(key)?.toString()?.trim().orEmpty()
            if (value.isNotBlank() && value != "null") cookies[key] = value
        }
        fun first(vararg names: String): String =
            names.firstNotNullOfOrNull { cookies[it]?.takeIf { v -> v.isNotBlank() } }.orEmpty()
        first("musicid", "musicId", "str_musicid", "userid", "uin").takeIf { it.isNotBlank() }?.let {
            cookies["musicid"] = it; cookies["uin"] = it; cookies["qqmusic_uin"] = it
        }
        first("musickey", "music_key", "qqmusic_key", "qm_keyst", "strMusicKey").takeIf { it.isNotBlank() }?.let {
            cookies["musickey"] = it; cookies["qqmusic_key"] = it; cookies["qm_keyst"] = it
        }
        first("avatar", "avatarUrl", "headpic", "head_url").takeIf { it.isNotBlank() }?.let {
            cookies["qqmusic_avatar"] = it
        }
        first("nick", "name").takeIf { it.isNotBlank() }?.let { if (!cookies.containsKey("nickname")) cookies["nickname"] = it }
    }

    private fun musicu(cookie: String?, module: String, method: String, param: JSONObject): JSONObject {
        val payload = JSONObject()
            .put("comm", JSONObject().put("ct", 24).put("cv", 0).put("platform", "yqq"))
            .put("req", JSONObject().put("module", module).put("method", method).put("param", param))
            .toString()
        val headers = mutableMapOf(
            "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
            "Accept" to "application/json, text/plain, */*"
        )
        if (!cookie.isNullOrBlank()) headers["Cookie"] = cookie
        val resp = request(
            "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
            contentType = "application/x-www-form-urlencoded", headers = headers
        )
        return runCatching { JSONObject(resp.body) }.getOrDefault(JSONObject())
    }

    fun fetchRecommendedPlaylists(cookie: String?, limit: Int = 30): List<NeteasePlaylist> {
        val root = runCatching {
            musicu(
                cookie, "playlist.HotRecommendServer", "get_hot_recommend",
                JSONObject().put("async", 1).put("cmd", 2)
            )
        }.getOrNull() ?: return emptyList()
        val arr = root.optJSONObject("req")?.optJSONObject("data")?.optJSONArray("v_hot") ?: return emptyList()
        val list = mutableListOf<NeteasePlaylist>()
        for (i in 0 until minOf(arr.length(), limit)) {
            val item = arr.optJSONObject(i) ?: continue
            val dissId = item.optLong("content_id")
            if (dissId <= 0) continue
            list.add(
                NeteasePlaylist(
                    id = dissId,
                    name = item.optString("title"),
                    coverUrl = item.optString("cover").replace("http://", "https://"),
                    trackCount = 0,
                    playCount = item.optLong("listen_num"),
                    source = "qq"
                )
            )
        }
        return list
    }

    private fun coverFromAlbumMid(albumMid: String): String =
        if (albumMid.isBlank()) "" else "https://y.gtimg.cn/music/photo_new/T002R300x300M000$albumMid.jpg"

    fun fetchPlaylistTracks(dissId: Long, cookie: String?): List<NeteaseTrack> {
        val url = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?type=1&json=1&utf8=1" +
            "&onlysong=0&new_format=1&disstid=$dissId&format=json&inCharset=utf8&outCharset=utf-8" +
            "&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        if (!cookie.isNullOrBlank()) headers["Cookie"] = cookie
        val resp = runCatching { request(url, headers = headers) }.getOrNull() ?: return emptyList()
        val root = runCatching { JSONObject(resp.body) }.getOrNull() ?: return emptyList()
        val cd = root.optJSONArray("cdlist")?.optJSONObject(0) ?: return emptyList()
        val songs = cd.optJSONArray("songlist") ?: JSONArray()
        val list = mutableListOf<NeteaseTrack>()
        for (i in 0 until songs.length()) {
            val item = songs.optJSONObject(i) ?: continue
            list.add(parseQqTrack(item))
        }
        return list
    }

    private fun parseQqTrack(item: JSONObject): NeteaseTrack {
        val singers = item.optJSONArray("singer")
        val names = mutableListOf<String>()
        if (singers != null) {
            for (j in 0 until singers.length()) {
                singers.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { names.add(it) }
            }
        }
        val album = item.optJSONObject("album")
        val albumMid = album?.optString("mid").orEmpty().ifBlank { item.optString("albummid") }
        val mid = item.optString("mid").ifBlank { item.optString("songmid") }
        val mediaMid = item.optJSONObject("file")?.optString("media_mid").orEmpty()
            .ifBlank { item.optString("media_mid") }
        return NeteaseTrack(
            id = item.optLong("id", mid.hashCode().toLong()),
            name = item.optString("name").ifBlank { item.optString("songname") },
            artists = names.joinToString(" / ").ifBlank { "未知歌手" },
            album = album?.optString("name").orEmpty().ifBlank { item.optString("albumname") },
            coverUrl = coverFromAlbumMid(albumMid),
            durationMs = item.optLong("interval") * 1000,
            source = "qq",
            qqMid = mid,
            qqMediaMid = mediaMid
        )
    }

    fun searchSongs(keyword: String, cookie: String?): List<NeteaseTrack> {
        val root = runCatching {
            musicu(
                cookie, "music.search.SearchCgiService", "DoSearchForQQMusicDesktop",
                JSONObject().put("num_per_page", 30).put("page_num", 1)
                    .put("query", keyword).put("search_type", 0)
            )
        }.getOrNull() ?: return emptyList()
        val list = root.optJSONObject("req")?.optJSONObject("data")
            ?.optJSONObject("body")?.optJSONObject("song")?.optJSONArray("list") ?: return emptyList()
        return (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(::parseQqTrack) }
            .filter { it.qqMid.isNotBlank() }
    }

    fun searchPlaylists(keyword: String, cookie: String?): List<NeteasePlaylist> {
        val root = runCatching {
            musicu(
                cookie, "music.search.SearchCgiService", "DoSearchForQQMusicDesktop",
                JSONObject().put("num_per_page", 24).put("page_num", 1)
                    .put("query", keyword).put("search_type", 3)
            )
        }.getOrNull() ?: return emptyList()
        val body = root.optJSONObject("req")?.optJSONObject("data")?.optJSONObject("body") ?: return emptyList()
        val list = body.optJSONObject("songlist")?.optJSONArray("list")
            ?: body.optJSONObject("gedan")?.optJSONArray("list") ?: return emptyList()
        val result = mutableListOf<NeteasePlaylist>()
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val dissId = item.optLong("dissid", item.optLong("id"))
            if (dissId <= 0) continue
            result.add(
                NeteasePlaylist(
                    id = dissId,
                    name = item.optString("dissname").ifBlank { item.optString("name") },
                    coverUrl = item.optString("imgurl").ifBlank { item.optString("cover") }
                        .replace("http://", "https://"),
                    trackCount = item.optInt("songnum"),
                    playCount = item.optLong("listennum"),
                    source = "qq"
                )
            )
        }
        return result
    }

    fun fetchSongUrl(mid: String, mediaMid: String, cookie: String?): String? {
        if (mid.isBlank()) return null
        val session = parseCookie(cookie.orEmpty())
        val uin = session["qqmusic_uin"].orEmpty().ifBlank { session["uin"].orEmpty() }.ifBlank { "0" }
        val guid = "1234567890"
        val filename = "C400${mediaMid.ifBlank { mid }}.m4a"
        val param = JSONObject()
            .put("guid", guid)
            .put("songmid", JSONArray().put(mid))
            .put("songtype", JSONArray().put(0))
            .put("uin", uin)
            .put("loginflag", if (cookie.isNullOrBlank()) 0 else 1)
            .put("platform", "20")
            .put("filename", JSONArray().put(filename))
        val root = runCatching {
            musicu(cookie, "vkey.GetVkeyServer", "CgiGetVkey", param)
        }.getOrNull() ?: return null
        val data = root.optJSONObject("req")?.optJSONObject("data") ?: return null
        val info = data.optJSONArray("midurlinfo")?.optJSONObject(0) ?: return null
        val purl = info.optString("purl")
        if (purl.isBlank()) return null
        val sip = data.optJSONArray("sip")?.optString(0).orEmpty()
            .ifBlank { "https://isure.stream.qqmusic.qq.com/" }
        return if (purl.startsWith("http")) purl else sip + purl
    }
}
