package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class NeteaseProfile(val userId: Long, val nickname: String, val avatarUrl: String)
data class NeteasePlaylist(val id: Long, val name: String, val coverUrl: String, val trackCount: Int, val playCount: Long)
data class NeteaseTrack(val id: Long, val name: String, val artists: String, val album: String, val coverUrl: String, val durationMs: Long)

sealed class QrState {
    object Waiting : QrState()
    object Scanned : QrState()
    object Expired : QrState()
    data class Success(val cookie: String) : QrState()
    data class Failed(val message: String) : QrState()
}

object Netease {
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private val deviceId = "zymusic_" + UUID.randomUUID().toString().replace("-", "")

    private fun md5Hex(text: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private fun eapiParams(path: String, payload: JSONObject, cookie: String?, androidClient: Boolean = false): String {
        val now = System.currentTimeMillis()
        val session = parseCookie(cookie.orEmpty())
        val header = JSONObject()
        header.put("osver", if (androidClient) "14" else "Microsoft-Windows-10-Professional-build-19045-64bit")
        header.put("deviceId", deviceId)
        header.put("os", if (androidClient) "android" else "pc")
        header.put("appver", if (androidClient) "9.5.70" else "3.1.17.204416")
        header.put("versioncode", if (androidClient) "9005070" else "140")
        header.put("mobilename", "")
        header.put("buildver", (now / 1000).toString())
        header.put("resolution", "1920x1080")
        header.put("__csrf", session["__csrf"].orEmpty())
        header.put("channel", "netease")
        header.put("requestId", "${now}_${(0..999).random().toString().padStart(4, '0')}")
        if (androidClient) header.put("sDeviceId", deviceId)
        session["MUSIC_U"]?.let { header.put("MUSIC_U", it) }
        session["MUSIC_A"]?.let { header.put("MUSIC_A", it) }
        val data = JSONObject(payload.toString())
        data.put("e_r", false)
        data.put("header", header)
        val text = data.toString()
        val digest = md5Hex("nobody${path}use${text}md5forencrypt")
        val plain = "$path-36cd479b6b5-$text-36cd479b6b5-$digest"
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(EAPI_KEY.toByteArray(), "AES"))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it.toInt() and 0xff) }
    }

    private fun eapiCookieHeader(androidClient: Boolean = false): String {
        val now = System.currentTimeMillis()
        val entries = linkedMapOf(
            "osver" to if (androidClient) "14" else "Microsoft-Windows-10-Professional-build-19045-64bit",
            "deviceId" to deviceId,
            "os" to if (androidClient) "android" else "pc",
            "appver" to if (androidClient) "9.5.70" else "3.1.17.204416",
            "versioncode" to if (androidClient) "9005070" else "140",
            "mobilename" to "",
            "buildver" to (now / 1000).toString(),
            "resolution" to "1920x1080",
            "__csrf" to "",
            "channel" to "netease",
            "requestId" to "${now}_${(0..999).random().toString().padStart(4, '0')}"
        )
        if (androidClient) entries["sDeviceId"] = deviceId
        return entries.entries.joinToString("; ") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
    }

    private fun parseCookie(cookie: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        cookie.split(';').forEach { segment ->
            val name = segment.substringBefore('=', "").trim()
            if (name.isNotBlank() && '=' in segment) {
                map[name] = segment.substringAfter('=').trim()
            }
        }
        return map
    }

    private data class HttpResult(val body: String, val setCookies: List<String>)

    private fun postForm(url: String, form: Map<String, String>, headers: Map<String, String>): HttpResult {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.doOutput = true
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        val body = form.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()
        val cookies = mutableListOf<String>()
        var i = 1
        while (true) {
            val key = conn.getHeaderFieldKey(i) ?: break
            if (key.equals("Set-Cookie", ignoreCase = true)) {
                conn.getHeaderField(i)?.let { cookies.add(it) }
            }
            i++
        }
        conn.disconnect()
        return HttpResult(text, cookies)
    }

    private fun getJson(url: String, cookie: String?): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
        conn.setRequestProperty("Referer", "https://music.163.com/")
        if (!cookie.isNullOrBlank()) conn.setRequestProperty("Cookie", cookie)
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()
        conn.disconnect()
        return JSONObject(text.ifBlank { "{}" })
    }

    private fun eapiPost(path: String, payload: JSONObject, cookie: String? = null, androidClient: Boolean = false): HttpResult {
        val params = eapiParams(path, payload, cookie, androidClient)
        return postForm(
            "https://interface.music.163.com/eapi/" + path.removePrefix("/api/"),
            mapOf("params" to params),
            mapOf(
                "User-Agent" to if (androidClient)
                    "NeteaseMusic/9.5.70.260826211913(9005070);Dalvik/2.1.0 (Linux; U; Android 14)"
                else
                    "NeteaseMusic 9.0.90/5038 (iPhone; iOS 16.2; zh_CN)",
                "Cookie" to eapiCookieHeader(androidClient)
            )
        )
    }

    fun createQrKey(): String {
        val payload = JSONObject().put("type", 3)
        val result = eapiPost("/api/login/qrcode/unikey", payload)
        val json = JSONObject(result.body.ifBlank { "{}" })
        val key = json.optString("unikey")
        if (key.isBlank()) throw IllegalStateException("网易云没有返回登录二维码")
        return key
    }

    fun qrContent(key: String): String = "https://music.163.com/login?codekey=$key"

    fun checkQr(key: String): QrState {
        val payload = JSONObject().put("key", key).put("type", 3)
        val result = eapiPost("/api/login/qrcode/client/login", payload)
        val json = JSONObject(result.body.ifBlank { "{}" })
        return when (json.optInt("code")) {
            800 -> QrState.Expired
            801 -> QrState.Waiting
            802 -> QrState.Scanned
            803 -> {
                val cookie = extractCookie(json.optString("cookie"), result.setCookies)
                if (cookie.isBlank()) QrState.Failed("登录成功，但没有收到账号凭证")
                else QrState.Success(cookie)
            }
            else -> QrState.Failed(json.optString("message").ifBlank { "登录失败（${json.optInt("code")}）" })
        }
    }

    private fun extractCookie(bodyCookie: String, setCookies: List<String>): String {
        val entries = linkedMapOf<String, String>()
        val attrs = setOf("path", "domain", "expires", "max-age", "secure", "httponly", "samesite")
        fun accept(segment: String) {
            val name = segment.substringBefore('=', "").trim()
            if (name.isBlank() || '=' !in segment) return
            if (name.lowercase() in attrs) return
            entries[name] = segment.substringAfter('=').trim()
        }
        setCookies.forEach { accept(it.substringBefore(';')) }
        bodyCookie.split(';').forEach { accept(it) }
        return entries.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun fetchProfile(cookie: String): NeteaseProfile? {
        val json = getJson("https://music.163.com/api/nuser/account/get?timestamp=${System.currentTimeMillis()}", cookie)
        val profile = json.optJSONObject("profile") ?: return null
        val account = json.optJSONObject("account")
        val userId = profile.optLong("userId", account?.optLong("id", 0) ?: 0)
        if (userId <= 0) return null
        return NeteaseProfile(
            userId = userId,
            nickname = profile.optString("nickname").ifBlank { "网易云用户" },
            avatarUrl = profile.optString("avatarUrl")
        )
    }

    fun fetchUserPlaylists(uid: Long, cookie: String): List<NeteasePlaylist> {
        val json = getJson("https://music.163.com/api/user/playlist?uid=$uid&limit=100&offset=0", cookie)
        val arr = json.optJSONArray("playlist") ?: JSONArray()
        val list = mutableListOf<NeteasePlaylist>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            list.add(
                NeteasePlaylist(
                    id = item.optLong("id"),
                    name = item.optString("name"),
                    coverUrl = item.optString("coverImgUrl"),
                    trackCount = item.optInt("trackCount"),
                    playCount = item.optLong("playCount")
                )
            )
        }
        return list
    }

    fun fetchPlaylistTracks(playlistId: Long, cookie: String): List<NeteaseTrack> {
        val json = getJson("https://music.163.com/api/v6/playlist/detail?id=$playlistId&n=100000&s=0", cookie)
        val playlist = json.optJSONObject("playlist") ?: return emptyList()
        val tracks = playlist.optJSONArray("tracks") ?: JSONArray()
        val list = mutableListOf<NeteaseTrack>()
        for (i in 0 until tracks.length()) {
            val item = tracks.optJSONObject(i) ?: continue
            val artists = item.optJSONArray("ar")
            val artistNames = mutableListOf<String>()
            if (artists != null) {
                for (j in 0 until artists.length()) {
                    artists.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { artistNames.add(it) }
                }
            }
            val album = item.optJSONObject("al")
            list.add(
                NeteaseTrack(
                    id = item.optLong("id"),
                    name = item.optString("name"),
                    artists = artistNames.joinToString(" / "),
                    album = album?.optString("name").orEmpty(),
                    coverUrl = album?.optString("picUrl").orEmpty(),
                    durationMs = item.optLong("dt")
                )
            )
        }
        return list
    }

    val qualityLevels = listOf(
        "sky" to "沉浸环绕声",
        "jymaster" to "超清母带",
        "jyeffect" to "高清臻音",
        "hires" to "Hi-Res",
        "lossless" to "无损 SQ",
        "exhigh" to "极高 HQ",
        "standard" to "标准"
    )

    fun fetchSongUrl(songId: Long, cookie: String?, level: String = "exhigh"): Pair<String, String>? {
        val start = qualityLevels.indexOfFirst { it.first == level }.takeIf { it >= 0 } ?: 5
        for ((candidate, _) in qualityLevels.drop(start)) {
            val payload = JSONObject()
                .put("ids", "[$songId]")
                .put("level", candidate)
                .put("encodeType", if (candidate == "sky") "mp3" else "flac")
            if (candidate == "sky") payload.put("immerseType", "c51")
            val result = runCatching {
                eapiPost("/api/song/enhance/player/url/v1", payload, cookie, androidClient = true)
            }.getOrNull() ?: continue
            val json = runCatching { JSONObject(result.body.ifBlank { "{}" }) }.getOrNull() ?: continue
            val item = json.optJSONArray("data")?.optJSONObject(0) ?: continue
            val url = item.optString("url")
            if (url.isNotBlank()) {
                val actual = item.optString("level").ifBlank { candidate }
                return url to actual
            }
        }
        val plain = runCatching {
            getJson(
                "https://music.163.com/api/song/enhance/player/url?id=$songId&ids=[$songId]&br=320000",
                cookie
            )
        }.getOrNull() ?: return null
        val item = plain.optJSONArray("data")?.optJSONObject(0) ?: return null
        val url = item.optString("url")
        return if (url.isBlank()) null else url to "standard"
    }
}
