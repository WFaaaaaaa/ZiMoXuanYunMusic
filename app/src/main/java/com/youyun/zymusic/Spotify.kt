package com.youyun.zymusic

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

object Spotify {
    const val REDIRECT_URI = "http://127.0.0.1:8989/login"
    private const val SCOPES =
        "streaming user-read-email user-read-private user-read-playback-state user-modify-playback-state " +
            "user-library-read user-top-read playlist-read-private playlist-read-collaborative"
    private const val API = "https://api.spotify.com/v1"

    class DeviceUnavailable : IOException("Spotify 播放设备不可用，请重试")

    private fun prefs(context: Context) =
        context.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE)

    fun sanitizeClientId(value: String): String {
        val candidates = Regex("[0-9a-fA-F]{32}").findAll(value).map { it.value }.toList()
        if (candidates.isNotEmpty()) return candidates.last().lowercase()
        return value.filter { it.isLetterOrDigit() }.lowercase()
    }

    fun validClientId(value: String): Boolean =
        sanitizeClientId(value).matches(Regex("[0-9a-f]{32}"))

    fun clientId(context: Context): String {
        val raw = prefs(context).getString("client_id", "") ?: ""
        val clean = sanitizeClientId(raw)
        if (clean != raw && validClientId(clean)) {
            prefs(context).edit().putString("client_id", clean).apply()
        }
        return clean
    }

    fun configure(context: Context, id: String) {
        val clean = sanitizeClientId(id)
        require(validClientId(clean)) { "Client ID 应为 32 位字母数字" }
        val p = prefs(context)
        if (clientId(context) != clean) {
            p.edit().remove("access").remove("refresh").remove("expires")
                .remove("name").remove("premium").apply()
        }
        p.edit().putString("client_id", clean).apply()
    }

    fun loggedIn(context: Context): Boolean =
        clientId(context).isNotBlank() && !prefs(context).getString("refresh", null).isNullOrBlank()

    fun profileName(context: Context): String = prefs(context).getString("name", "") ?: ""

    fun logout(context: Context) {
        prefs(context).edit().remove("access").remove("refresh").remove("expires")
            .remove("name").remove("premium").remove("verifier").remove("state").apply()
    }

    private fun randomString(length: Int): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = SecureRandom()
        return buildString { repeat(length) { append(chars[random.nextInt(chars.length)]) } }
    }

    fun authorizeUrl(context: Context): String {
        val id = clientId(context)
        check(validClientId(id)) { "Client ID 应为 32 位小写字母数字，请从开发者控制台应用 Settings 里重新复制" }
        val verifier = randomString(64)
        val state = randomString(48)
        prefs(context).edit().putString("verifier", verifier).putString("state", state)
            .putLong("started", System.currentTimeMillis()).apply()
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.UTF_8)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        return Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
            .appendQueryParameter("client_id", id)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", SCOPES)
            .build().toString()
    }

    fun isRedirect(url: String): Boolean = url.substringBefore('?') == REDIRECT_URI

    private fun formRequest(url: String, fields: Map<String, String>): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        val body = fields.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
        conn.disconnect()
        return code to text
    }

    private fun saveTokens(context: Context, root: JSONObject) {
        val access = root.optString("access_token").takeIf { it.isNotBlank() }
            ?: throw IOException("Spotify 登录失败：没有拿到访问令牌")
        val edit = prefs(context).edit()
            .putString("access", access)
            .putLong("expires", System.currentTimeMillis() + root.optLong("expires_in", 3600) * 1000)
        root.optString("refresh_token").takeIf { it.isNotBlank() }?.let { edit.putString("refresh", it) }
        edit.apply()
    }

    fun finishLogin(context: Context, redirectUrl: String) {
        val uri = Uri.parse(redirectUrl)
        val p = prefs(context)
        val expected = p.getString("state", null)
        val verifier = p.getString("verifier", null)
        val started = p.getLong("started", 0L)
        p.edit().remove("verifier").remove("state").remove("started").apply()
        if (expected == null || verifier == null || uri.getQueryParameter("state") != expected ||
            System.currentTimeMillis() - started !in 0L..600_000L
        ) throw IOException("Spotify 登录已过期，请重新登录")
        uri.getQueryParameter("error")?.let { throw IOException("Spotify 授权被拒绝（$it）") }
        val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
            ?: throw IOException("Spotify 登录失败：没有拿到授权码")
        val (status, body) = formRequest(
            "https://accounts.spotify.com/api/token",
            mapOf(
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to REDIRECT_URI,
                "client_id" to clientId(context),
                "code_verifier" to verifier
            )
        )
        if (status !in 200..299) throw IOException("Spotify 登录失败（$status），请检查 Client ID 与重定向 URI")
        saveTokens(context, JSONObject(body))
        runCatching { fetchProfile(context) }
    }

    @Synchronized
    fun accessToken(context: Context): String? {
        val p = prefs(context)
        if (clientId(context).isBlank()) return null
        val refresh = p.getString("refresh", null) ?: return null
        val token = p.getString("access", null)
        if (!token.isNullOrBlank() && System.currentTimeMillis() < p.getLong("expires", 0) - 60_000) {
            return token
        }
        val (status, body) = formRequest(
            "https://accounts.spotify.com/api/token",
            mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to refresh,
                "client_id" to clientId(context)
            )
        )
        if (status !in 200..299) {
            if (body.contains("invalid_grant")) logout(context)
            return null
        }
        saveTokens(context, JSONObject(body))
        return prefs(context).getString("access", null)
    }

    fun invalidate(context: Context) {
        prefs(context).edit().putLong("expires", 0).apply()
    }

    private fun request(
        context: Context,
        method: String,
        url: String,
        body: String? = null,
        retried: Boolean = false
    ): Pair<Int, String> {
        val token = accessToken(context)
            ?: throw IOException("请先在设置-音源登录 Spotify")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 20000
        conn.requestMethod = method
        conn.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val text = runCatching {
            (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
        conn.disconnect()
        if (code == 401 && !retried) {
            invalidate(context)
            return request(context, method, url, body, retried = true)
        }
        return code to text
    }

    private fun get(context: Context, url: String): JSONObject {
        val (code, body) = request(context, "GET", url)
        if (code !in 200..299) throw IOException(
            when (code) {
                403 -> "Spotify 请求被拒绝（403），账号地区或权限受限"
                429 -> "Spotify 请求太频繁，请稍后再试"
                else -> "Spotify 请求失败（$code）"
            }
        )
        return if (body.isBlank()) JSONObject() else JSONObject(body)
    }

    fun fetchProfile(context: Context): String {
        val root = get(context, "$API/me")
        val name = root.optString("display_name").ifBlank { root.optString("id") }
        prefs(context).edit().putString("name", name)
            .putBoolean("premium", root.optString("product") == "premium").apply()
        return name
    }

    fun isPremium(context: Context): Boolean = prefs(context).getBoolean("premium", false)

    private fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()
    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).mapNotNull { optJSONObject(it) }
    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    private fun hashId(raw: String): Long =
        raw.hashCode().toLong().let { if (it <= 0) -it + 1 else it }
    private fun imageOf(row: JSONObject): String =
        row.arr("images").objects().firstOrNull()?.optString("url").orEmpty()

    private fun track(row: JSONObject?, albumFallback: JSONObject? = null): NeteaseTrack? {
        val item = row ?: return null
        val id = item.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = item.optString("name").takeIf { it.isNotBlank() } ?: return null
        if (item.optBoolean("is_local")) return null
        val album = item.optJSONObject("album") ?: albumFallback
        return NeteaseTrack(
            id = hashId(id),
            name = name,
            artists = item.arr("artists").objects().joinToString(" / ") { it.optString("name") },
            album = album?.optString("name").orEmpty(),
            coverUrl = album?.let { imageOf(it) }.orEmpty(),
            durationMs = item.optLong("duration_ms"),
            source = "spotify",
            extraId = id
        )
    }

    private fun search(context: Context, query: String, type: String): JSONObject =
        get(context, "$API/search?q=${enc(query)}&type=$type&limit=25&market=from_token")
            .optJSONObject(type + "s") ?: JSONObject()

    fun trackById(context: Context, trackId: String): NeteaseTrack? = runCatching {
        track(get(context, "$API/tracks/$trackId?market=from_token"))
    }.getOrNull()

    fun searchSongs(context: Context, query: String): List<NeteaseTrack> =
        search(context, query, "track").arr("items").objects().mapNotNull { track(it) }

    fun searchAlbums(context: Context, query: String): List<Netease.SearchAlbum> =
        search(context, query, "album").arr("items").objects().mapNotNull { row ->
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Netease.SearchAlbum(
                id = hashId(id),
                name = row.optString("name"),
                artist = row.arr("artists").objects().joinToString(" / ") { it.optString("name") },
                coverUrl = imageOf(row),
                source = "spotify",
                extraId = id
            )
        }

    fun searchArtists(context: Context, query: String): List<Netease.SearchArtist> =
        search(context, query, "artist").arr("items").objects().mapNotNull { row ->
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Netease.SearchArtist(
                id = hashId(id),
                name = row.optString("name"),
                avatarUrl = imageOf(row),
                albumCount = 0,
                musicCount = row.optJSONObject("followers")?.optLong("total")?.toInt() ?: 0,
                source = "spotify",
                extraId = id
            )
        }

    private fun playlist(row: JSONObject): NeteasePlaylist? {
        val id = row.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = row.optString("name").takeIf { it.isNotBlank() } ?: return null
        return NeteasePlaylist(
            id = hashId(id),
            name = name,
            coverUrl = imageOf(row),
            trackCount = row.optJSONObject("tracks")?.optInt("total") ?: 0,
            playCount = 0L,
            source = "spotify",
            extraId = id
        )
    }

    fun searchPlaylists(context: Context, query: String): List<NeteasePlaylist> =
        search(context, query, "playlist").arr("items").objects().mapNotNull { playlist(it) }

    fun libraryPlaylists(context: Context): List<NeteasePlaylist> =
        get(context, "$API/me/playlists?limit=50").arr("items").objects()
            .mapNotNull { playlist(it) }

    private fun pagedItems(context: Context, firstUrl: String): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        var next: String? = firstUrl
        var pages = 0
        while (next != null && pages < 100) {
            val root = get(context, next)
            out.addAll(root.arr("items").objects())
            next = root.optString("next").takeIf { it.isNotBlank() }
            pages++
        }
        return out
    }

    fun albumTracks(context: Context, albumId: String): List<NeteaseTrack> {
        val album = get(context, "$API/albums/$albumId?market=from_token")
        val tracksObj = album.optJSONObject("tracks") ?: JSONObject()
        val out = tracksObj.arr("items").objects()
            .mapNotNull { track(it, album) }.toMutableList()
        var next = tracksObj.optString("next").takeIf { it.isNotBlank() }
        var pages = 0
        while (next != null && pages < 100) {
            val root = get(context, next)
            out.addAll(root.arr("items").objects().mapNotNull { track(it, album) })
            next = root.optString("next").takeIf { it.isNotBlank() }
            pages++
        }
        return out
    }

    fun artistTopSongs(context: Context, artistId: String): List<NeteaseTrack> =
        get(context, "$API/artists/$artistId/top-tracks?market=from_token")
            .arr("tracks").objects().mapNotNull { track(it) }

    fun playlistTracks(context: Context, playlistId: String): List<NeteaseTrack> =
        pagedItems(context, "$API/playlists/$playlistId/items?limit=100&market=from_token")
            .mapNotNull { track(it.optJSONObject("track") ?: it.optJSONObject("item")) }

    fun homeSections(context: Context): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val list = libraryPlaylists(context)
            if (list.isNotEmpty()) sections.add("我的歌单" to list)
        }
        runCatching {
            val entries = mutableListOf<NeteasePlaylist>()
            runCatching {
                val top = get(context, "$API/me/top/tracks?limit=20&time_range=medium_term")
                    .arr("items").objects().mapNotNull { track(it) }
                if (top.isNotEmpty()) {
                    entries.add(
                        NeteasePlaylist(
                            id = hashId("hub:top-tracks"),
                            name = "常听歌曲",
                            coverUrl = top.first().coverUrl,
                            trackCount = top.size,
                            playCount = 0L,
                            source = "spotify",
                            extraId = "hub:top-tracks"
                        )
                    )
                }
            }
            runCatching {
                val artists = get(context, "$API/me/top/artists?limit=20&time_range=medium_term")
                    .arr("items").objects()
                val first = artists.firstOrNull()
                if (first != null) {
                    entries.add(
                        NeteasePlaylist(
                            id = hashId("hub:top-artists"),
                            name = "常听歌手精选",
                            coverUrl = imageOf(first),
                            trackCount = artists.size,
                            playCount = 0L,
                            source = "spotify",
                            extraId = "hub:top-artists"
                        )
                    )
                }
            }
            if (entries.isNotEmpty()) sections.add("常听" to entries)
        }
        runCatching {
            val merged = mutableListOf<NeteasePlaylist>()
            for (term in listOf("Top Hits", "热歌", "Today's Top Hits")) {
                runCatching { merged.addAll(searchPlaylists(context, term)) }
                if (merged.distinctBy { it.extraId }.size >= 20) break
            }
            val list = merged.distinctBy { it.extraId }.take(20)
            if (list.isNotEmpty()) sections.add("精选歌单" to list)
        }
        return sections
    }

    fun hubTracks(context: Context, extraId: String): List<NeteaseTrack> = runCatching {
        when (extraId) {
            "hub:top-tracks" ->
                get(context, "$API/me/top/tracks?limit=50&time_range=medium_term")
                    .arr("items").objects().mapNotNull { track(it) }
                    .distinctBy { it.extraId }
            "hub:top-artists" ->
                get(context, "$API/me/top/artists?limit=5&time_range=medium_term")
                    .arr("items").objects().flatMap { artist ->
                        val artistId = artist.optString("id")
                        if (artistId.isBlank()) emptyList()
                        else runCatching { artistTopSongs(context, artistId) }
                            .getOrDefault(emptyList())
                    }.distinctBy { it.extraId }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    fun playOnDevice(context: Context, deviceId: String, trackId: String, positionMs: Long) {
        val body = JSONObject()
            .put("uris", JSONArray().put("spotify:track:$trackId"))
            .put("position_ms", positionMs.coerceAtLeast(0))
            .toString()
        val (code, _) = request(
            context, "PUT",
            "$API/me/player/play?device_id=${enc(deviceId)}", body
        )
        when {
            code in 200..299 -> Unit
            code == 404 -> throw DeviceUnavailable()
            code == 403 -> throw IOException("Spotify 播放需要 Premium 账号")
            else -> throw IOException("Spotify 播放失败（$code）")
        }
    }

    fun pauseOnDevice(context: Context, deviceId: String) {
        runCatching {
            request(context, "PUT", "$API/me/player/pause?device_id=${enc(deviceId)}")
        }
    }
}
