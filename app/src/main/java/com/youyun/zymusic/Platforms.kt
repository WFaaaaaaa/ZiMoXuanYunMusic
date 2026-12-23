package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

object Platforms {
    private fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        return conn.inputStream.bufferedReader().use { it.readText() }
            .replace("<!--KG_TAG_RES_START-->", "").replace("<!--KG_TAG_RES_END-->", "").trim()
    }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    @Volatile var kugouCookie: String = ""
    @Volatile var kugouConceptCookie: String = ""
    @Volatile var sodaCookie: String = ""
    @Volatile var kuwoCookie: String = ""

    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun cookieFields(cookie: String): Map<String, String> =
        cookie.split(';').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
        }.toMap()

    data class KugouQrTicket(val key: String, val image: android.graphics.Bitmap?, val device: Map<String, String>, val concept: Boolean = false)
    sealed class KugouQrState {
        object Waiting : KugouQrState()
        object Scanned : KugouQrState()
        object Expired : KugouQrState()
        data class Success(val cookie: String) : KugouQrState()
        data class Failed(val message: String) : KugouQrState()
    }

    private const val KUGOU_APPID = "1005"
    private const val KUGOU_CLIENTVER = "11083"
    private const val KUGOU_SALT = "NVPh5oo715z5DIWAeQlhMDsWXXQV4hwt"
    private const val KUGOU_UA = "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi"
    private const val KUGOU_ANDROID_CLIENTVER = "20489"
    private const val KUGOU_ANDROID_SALT = "OIlwieks28dk2k092lksi2UIkp"
    private const val KUGOU_ANDROID_UA = "Android15-1070-20489-46-0-DiscoveryDRADProtocol-wifi"
    private const val KUGOU_CONCEPT_APPID = "3116"
    private const val KUGOU_CONCEPT_CLIENTVER = "11440"
    private const val KUGOU_CONCEPT_SALT = "LnT6xpN3khm36zse0QzvmgTZ3waWdRSA"
    private const val KUGOU_CONCEPT_UA = "Android12-1070-11440-130-0-NetMusic-wifi"
    private fun kugouSource(concept: Boolean) = if (concept) "kugou_concept" else "kugou"
    private fun kugouName(concept: Boolean) = if (concept) "酷狗概念版" else "酷狗"

    private fun kugouSignedUrl(
        api: String, extra: Map<String, String>, device: Map<String, String>,
        body: String = "", uuidDash: Boolean = false, concept: Boolean = false,
        clientverOverride: String? = null, saltOverride: String? = null,
        uaOverride: String? = null
    ): Pair<String, Map<String, String>> {
        val mid = device["KUGOU_API_MID"]?.takeIf { it.isNotBlank() }
            ?: if (concept) device["kg_mid"]?.takeIf { it.isNotBlank() } ?: "-" else "-"
        val appid = if (concept) KUGOU_CONCEPT_APPID else KUGOU_APPID
        val clientver = clientverOverride
            ?: if (concept) KUGOU_CONCEPT_CLIENTVER else KUGOU_CLIENTVER
        val salt = saltOverride ?: if (concept) KUGOU_CONCEPT_SALT else KUGOU_SALT
        val params = linkedMapOf(
            "dfid" to (device["dfid"]?.takeIf { it.isNotBlank() } ?: "-"),
            "mid" to mid,
            "uuid" to if (!concept || uuidDash) "-" else mid,
            "appid" to appid,
            "clientver" to clientver,
            "clienttime" to (System.currentTimeMillis() / 1000).toString()
        ).apply { putAll(extra) }
        params["signature"] = md5Hex(
            salt + params.entries.sortedBy { it.key }.joinToString("") { "${it.key}=${it.value}" } +
                body + salt
        )
        val query = params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        val cookieHeader = device.entries.filter { it.value.isNotBlank() }.joinToString("; ") { "${it.key}=${it.value}" }
        val headers = mapOf(
            "User-Agent" to (uaOverride ?: if (concept) KUGOU_CONCEPT_UA else KUGOU_UA),
            "dfid" to params.getValue("dfid"), "mid" to params.getValue("mid"),
            "clienttime" to params.getValue("clienttime"),
            "kg-rc" to "1", "kg-thash" to "5d816a0", "kg-rec" to "1",
            "kg-rf" to "B9EDA08A64250DEFFBCADDEE00F8F25F",
            "Cookie" to cookieHeader
        )
        return "$api?$query" to headers
    }

    private fun kugouSignedGet(
        api: String, extra: Map<String, String>, device: Map<String, String>,
        uuidDash: Boolean = false, concept: Boolean = false,
        clientverOverride: String? = null, saltOverride: String? = null,
        uaOverride: String? = null
    ): JSONObject {
        val (url, headers) = kugouSignedUrl(
            api, extra, device, uuidDash = uuidDash, concept = concept,
            clientverOverride = clientverOverride, saltOverride = saltOverride,
            uaOverride = uaOverride
        )
        return JSONObject(get(url, headers))
    }

    private fun kugouSignedPost(
        api: String, extra: Map<String, String>, device: Map<String, String>,
        body: String, extraHeaders: Map<String, String> = emptyMap(), concept: Boolean = false,
        clientverOverride: String? = null, saltOverride: String? = null,
        uaOverride: String? = null
    ): JSONObject {
        val (url, headers) = kugouSignedUrl(
            api, extra, device, body = body, uuidDash = true, concept = concept,
            clientverOverride = clientverOverride, saltOverride = saltOverride,
            uaOverride = uaOverride
        )
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.doOutput = true
        (headers + extraHeaders).forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val text = (if (conn.responseCode in 200..399) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        return JSONObject(text.replace("<!--KG_TAG_RES_START-->", "").replace("<!--KG_TAG_RES_END-->", "").trim())
    }

    private fun kugouRegisterDfid(fields: Map<String, String>, concept: Boolean): String = runCatching {
        val guid = fields["KUGOU_API_GUID"]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString().lowercase()
        val key = (1..6).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
        val md5 = md5Hex(key)
        val data = JSONObject()
            .put("availableRamSize", 4983533568L).put("availableRomSize", 48114719L)
            .put("availableSDSize", 48114717L).put("basebandVer", "")
            .put("batteryLevel", 100).put("batteryStatus", 3).put("brand", "Redmi")
            .put("buildSerial", "unknown").put("device", "marble").put("imei", guid)
            .put("imsi", "").put("manufacturer", "Xiaomi").put("uuid", guid)
            .put("accelerometer", false).put("accelerometerValue", "")
            .put("gravity", false).put("gravityValue", "")
            .put("gyroscope", false).put("gyroscopeValue", "")
            .put("light", false).put("lightValue", "")
            .put("magnetic", false).put("magneticValue", "")
            .put("orientation", false).put("orientationValue", "")
            .put("pressure", false).put("pressureValue", "")
            .put("step_counter", false).put("step_counterValue", "")
            .put("temperature", false).put("temperatureValue", "").toString()
        fun aes(mode: Int, input: ByteArray): ByteArray {
            val cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(
                mode,
                javax.crypto.spec.SecretKeySpec(md5.substring(0, 16).toByteArray(), "AES"),
                javax.crypto.spec.IvParameterSpec(md5.substring(16, 32).toByteArray())
            )
            return cipher.doFinal(input)
        }
        val body = android.util.Base64.encodeToString(
            aes(javax.crypto.Cipher.ENCRYPT_MODE, data.toByteArray(Charsets.UTF_8)),
            android.util.Base64.NO_WRAP
        )
        val pubB64 = if (concept)
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDECi0Np2UR87scwrvTr72L6oO01rBbbBPriSDFPxr3Z5syug0O24QyQO8bg27+0+4kBzTBTBOZ/WWU0WryL1JSXRTXLgFVxtzIY41Pe7lPOgsfTCn5kZcvKhYKJesKnnJDNr5/abvTGf+rHG3YRwsCHcQ08/q6ifSioBszvb3QiwIDAQAB"
        else
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDIAG7QOELSYoIJvTFJhMpe1s/gbjDJX51HBNnEl5HXqTW6lQ7LC8jr9fWZTwusknp+sVGzwd40MwP6U5yDE27M/X1+UR4tvOGOqp94TJtQ1EPnWGWXngpeIW5GxoQGao1rmYWAu6oi1z9XkChrsUdC6DJE5E221wf/4WLFxwAtRQIDAQAB"
        val pub = java.security.KeyFactory.getInstance("RSA").generatePublic(
            java.security.spec.X509EncodedKeySpec(android.util.Base64.decode(pubB64, android.util.Base64.DEFAULT))
        )
        val rsa = javax.crypto.Cipher.getInstance("RSA/ECB/PKCS1Padding")
        rsa.init(javax.crypto.Cipher.ENCRYPT_MODE, pub)
        val p = rsa.doFinal(
            JSONObject().put("aes", key)
                .put("uid", fields["userid"]?.toLongOrNull() ?: 0L)
                .put("token", fields["token"].orEmpty()).toString().toByteArray(Charsets.UTF_8)
        ).joinToString("") { "%02x".format(it) }
        val device = fields.toMutableMap().apply { remove("dfid") }
        val (url, headers) = kugouSignedUrl(
            "https://userservice.kugou.com/risk/v3/r_register_dev",
            linkedMapOf("part" to "1", "platid" to "1", "p" to p),
            device, body = body, uuidDash = true, concept = concept,
            clientverOverride = if (concept) null else KUGOU_ANDROID_CLIENTVER,
            saltOverride = if (concept) null else KUGOU_ANDROID_SALT,
            uaOverride = if (concept) null else KUGOU_ANDROID_UA
        )
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.doOutput = true
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val raw = (if (conn.responseCode in 200..399) conn.inputStream else conn.errorStream)
            ?.readBytes() ?: ByteArray(0)
        val text = String(aes(javax.crypto.Cipher.DECRYPT_MODE, raw), Charsets.UTF_8)
        val dfid = JSONObject(text).optJSONObject("data")?.optString("dfid").orEmpty()
        AppLog.event(
            AppLog.LOGIN, "kugou_register_dev",
            "platform" to kugouSource(concept), "ok" to dfid.isNotBlank()
        )
        dfid
    }.getOrElse {
        AppLog.error(AppLog.LOGIN, "kugou_register_dev_failed", it, "platform" to kugouSource(concept))
        ""
    }

    private fun ensureKugouDfid(fields: Map<String, String>, concept: Boolean): Map<String, String> {
        if (!fields["dfid"].isNullOrBlank() && fields["dfid"] != "-") return fields
        val dfid = kugouRegisterDfid(fields, concept)
        if (dfid.isBlank()) return fields
        val updated = fields.toMutableMap().apply { put("dfid", dfid) }
        val cookie = updated.entries.joinToString("; ") { "${it.key}=${it.value}" }
        if (concept) kugouConceptCookie = cookie else kugouCookie = cookie
        runCatching {
            AppContextHolder.context
                .getSharedPreferences("zymusic", android.content.Context.MODE_PRIVATE)
                .edit().putString(if (concept) "kugou_concept_cookie" else "kugou_cookie", cookie).apply()
        }
        return updated
    }

    fun createKugouQr(concept: Boolean = false): KugouQrTicket {
        val guid = UUID.randomUUID().toString().lowercase()
        val mid = if (concept) md5Hex(guid) else
            java.math.BigInteger(1, MessageDigest.getInstance("MD5").digest(guid.toByteArray())).toString()
        val device = mapOf("KUGOU_API_GUID" to guid, "KUGOU_API_MID" to mid)
        val extra = if (concept) linkedMapOf(
            "type" to "1", "plat" to "4",
            "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=$KUGOU_CONCEPT_APPID&"
        ) else linkedMapOf(
            "appid" to "1001", "type" to "1", "plat" to "4",
            "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=1005&",
            "srcappid" to "2919"
        )
        val root = kugouSignedGet(
            "https://login-user.kugou.com/v2/qrcode", extra, device, concept = concept
        )
        val data = root.optJSONObject("data") ?: root
        val key = data.optString("qrcode").ifBlank { data.optString("key") }
        check(key.isNotBlank()) { root.optString("error").ifBlank { "${kugouName(concept)}二维码创建失败" } }
        val img = data.optString("qrcode_img").substringAfter("base64,", "")
        val bitmap = runCatching {
            val bytes = android.util.Base64.decode(img, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: if (!concept) null else runCatching {
            val content = "https://h5.kugou.com/apps/loginQRCode/html/index.html?qrcode=$key"
            val size = 720
            val matrix = com.google.zxing.qrcode.QRCodeWriter()
                .encode(content, com.google.zxing.BarcodeFormat.QR_CODE, size, size)
            android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.RGB_565).also { bmp ->
                for (x in 0 until size) for (y in 0 until size) {
                    bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
        }.getOrNull()
        return KugouQrTicket(key, bitmap, device, concept)
    }

    fun checkKugouQr(ticket: KugouQrTicket): KugouQrState = runCatching {
        val extra = if (ticket.concept) linkedMapOf("plat" to "4", "qrcode" to ticket.key)
        else linkedMapOf(
            "plat" to "4", "srcappid" to "2919", "qrcode" to ticket.key,
            "dev" to (ticket.device["KUGOU_API_MID"] ?: "-")
        )
        val root = kugouSignedGet(
            "https://login-user.kugou.com/v2/get_userinfo_qrcode",
            extra, ticket.device, concept = ticket.concept
        )
        val data = root.optJSONObject("data") ?: root
        when (data.optInt("status", -99)) {
            1 -> KugouQrState.Waiting
            2, 3 -> KugouQrState.Scanned
            -1, 0, 5, 6 -> KugouQrState.Expired
            4 -> {
                val token = data.optString("token")
                val userId = data.optString("userid")
                if (token.isBlank() || userId.isBlank() || userId == "0") {
                    KugouQrState.Failed("${kugouName(ticket.concept)}扫码成功，但账号票据不完整")
                } else {
                    val fields = linkedMapOf<String, String>()
                    fields.putAll(ticket.device)
                    val it = data.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        val v = data.optString(k)
                        if (v.isNotBlank() && !v.startsWith("{") && !v.startsWith("[")) fields[k] = v
                    }
                    fields["token"] = token
                    fields["userid"] = userId
                    fields["kg_mid"] = ticket.device["KUGOU_API_MID"].orEmpty()
                    KugouQrState.Success(fields.entries.joinToString("; ") { "${it.key}=${it.value}" })
                }
            }
            else -> KugouQrState.Failed(root.optString("error").ifBlank { "${kugouName(ticket.concept)}登录状态异常" })
        }
    }.getOrElse { KugouQrState.Failed("${kugouName(ticket.concept)}登录请求失败：${it.message}") }

    private fun clearKugouLogin(concept: Boolean, code: Int, message: String) {
        if (concept) kugouConceptCookie = "" else kugouCookie = ""
        val persisted = runCatching {
            AppContextHolder.context
                .getSharedPreferences("zymusic", android.content.Context.MODE_PRIVATE)
                .edit()
                .remove(if (concept) "kugou_concept_cookie" else "kugou_cookie")
                .apply()
            true
        }.getOrDefault(false)
        AppLog.event(
            AppLog.LOGIN, "kugou_login_cleared",
            "platform" to kugouSource(concept), "code" to code,
            "persisted" to persisted, "message" to message.take(200)
        )
    }

    fun kugouUserPlaylists(concept: Boolean = false, retriedDfid: Boolean = false): List<NeteasePlaylist> {
        var fields = ensureKugouDfid(
            cookieFields(if (concept) kugouConceptCookie else kugouCookie), concept
        )
        val userId = fields["userid"].orEmpty(); val token = fields["token"].orEmpty()
        if (userId.isBlank() || token.isBlank()) return emptyList()
        val cloud = mutableListOf<NeteasePlaylist>()
        for (page in 1..20) {
            val rows = try {
                val body = JSONObject()
                    .put("userid", userId.toLongOrNull() ?: 0L).put("token", token).put("total_ver", 979)
                    .put("type", 2).put("page", page).put("pagesize", 30).toString()
                val root = kugouSignedPost(
                    "https://gateway.kugou.com/v7/get_all_list",
                    linkedMapOf("plat" to "1", "userid" to userId, "token" to token),
                    fields, body, mapOf("x-router" to "cloudlist.service.kugou.com"),
                    concept = concept,
                    clientverOverride = if (concept) null else KUGOU_ANDROID_CLIENTVER,
                    saltOverride = if (concept) null else KUGOU_ANDROID_SALT,
                    uaOverride = if (concept) null else KUGOU_ANDROID_UA
                )
                val data = root.optJSONObject("data") ?: root
                val code = listOf(root, data).firstNotNullOfOrNull { o ->
                    listOf("error_code", "errcode", "code")
                        .firstOrNull { o.has(it) }?.let { o.optInt(it) }
                } ?: 0
                val status = if (root.has("status")) root.optInt("status", -1) else -1
                val message = listOf(root, data).firstNotNullOfOrNull { o ->
                    listOf("error_msg", "error", "message", "msg")
                        .firstOrNull { o.optString(it).isNotBlank() }
                        ?.let { o.optString(it) }
                }.orEmpty()
                val list = data.optJSONArray("info") ?: data.optJSONArray("list")
                if (list == null || code != 0 || status == 0) {
                    AppLog.event(
                        AppLog.LOGIN, "kugou_playlists_failed",
                        "platform" to kugouSource(concept), "page" to page,
                        "code" to code, "status" to status,
                        "rows" to (list?.length() ?: -1), "message" to message.take(200)
                    )
                    val lower = message.lowercase()
                    val tokenInvalid = code in setOf(20017, 20018, 51002) ||
                        listOf(
                            "未登录", "请登录", "登录已过期", "登录失效",
                            "token失效", "token过期", "token无效",
                            "token expired", "token invalid"
                        ).any { it in lower }
                    if (tokenInvalid) clearKugouLogin(concept, code, message)
                    if (code == 20028 && page == 1 && !retriedDfid) {
                        val refreshed = ensureKugouDfid(fields - "dfid", concept)
                        if (!refreshed["dfid"].isNullOrBlank()) {
                            return kugouUserPlaylists(concept, retriedDfid = true)
                        }
                    }
                    break
                }
                if (page == 1 && list.length() == 0) {
                    AppLog.event(
                        AppLog.LOGIN, "kugou_playlists_empty",
                        "platform" to kugouSource(concept), "code" to code,
                        "status" to status, "message" to message.take(200)
                    )
                }
                list
            } catch (e: Exception) {
                AppLog.error(
                    AppLog.LOGIN, "kugou_playlists_failed", e,
                    "platform" to kugouSource(concept), "page" to page
                )
                break
            }
            if (rows.length() == 0) break
            for (i in 0 until rows.length()) {
                val o = rows.optJSONObject(i) ?: continue
                val gcid = o.optString("global_collection_id")
                val name = o.optString("name").ifBlank { o.optString("listname") }
                if (gcid.isBlank() || name.isBlank()) continue
                cloud.add(
                    NeteasePlaylist(
                        id = gcid.hashCode().toLong(),
                        name = name,
                        coverUrl = listOf(
                            "pic", "imgurl", "img", "cover", "cover_url", "flexible_cover",
                            "image", "Image", "list_pic", "special_img", "union_cover"
                        ).firstNotNullOfOrNull { o.optString(it).takeIf { v -> v.isNotBlank() } }
                            .orEmpty()
                            .ifBlank {
                                o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                            }
                            .replace("{size}", "400").replace("http://", "https://"),
                        trackCount = o.optString("count").toIntOrNull() ?: o.optInt("count"),
                        playCount = o.optLong("playcount"), source = kugouSource(concept),
                        liked = name in setOf("我喜欢", "我喜欢的音乐", "我的收藏") || o.optString("listid") == "1",
                        extraId = "hub:cloud:$gcid"
                    )
                )
            }
            if (rows.length() < 30) break
        }
        val result = cloud.distinctBy { it.extraId }.map { playlist ->
            if (playlist.coverUrl.isNotBlank()) playlist
            else {
                val cover = runCatching {
                    kugouHubTracks(playlist.extraId, concept).firstOrNull()?.coverUrl.orEmpty()
                }.getOrDefault("")
                if (cover.isBlank()) playlist else playlist.copy(coverUrl = cover)
            }
        }
        if (result.isNotEmpty()) {
            AppLog.event(
                AppLog.LOGIN, "kugou_playlists_ok",
                "platform" to kugouSource(concept), "count" to result.size
            )
        }
        return result
    }

    // ---------- 酷狗 ----------
    fun kugouSearch(keyword: String, concept: Boolean = false): List<NeteaseTrack> {
        val fields = cookieFields(if (concept) kugouConceptCookie else kugouCookie)
        val device = fields.ifEmpty {
            val guid = UUID.randomUUID().toString().lowercase()
            mapOf("KUGOU_API_GUID" to guid, "KUGOU_API_MID" to md5Hex(guid))
        }
        val primary = if (!concept) emptyList() else runCatching {
            val root = kugouSignedGet(
                "https://complexsearch.kugou.com/v2/search/song",
                linkedMapOf(
                    "keyword" to keyword, "page" to "1", "pagesize" to "30",
                    "platform" to "AndroidFilter",
                    "userid" to fields["userid"].orEmpty().ifBlank { "0" }
                ), device, concept = true
            )
            val lists = root.optJSONObject("data")?.optJSONArray("lists") ?: return@runCatching emptyList()
            (0 until lists.length()).mapNotNull { i ->
                val o = lists.optJSONObject(i) ?: return@mapNotNull null
                val hash = o.optString("SQFileHash").ifBlank { o.optString("HQFileHash") }
                    .ifBlank { o.optString("FileHash") }
                val name = o.optString("SongName").ifBlank { o.optString("FileName") }
                if (hash.isBlank() || name.isBlank()) return@mapNotNull null
                val albumId = o.optString("AlbumID").ifBlank { o.optString("AlbumId") }
                    .ifBlank { o.optString("album_id") }
                NeteaseTrack(
                    id = o.optLong("Audioid").takeIf { it > 0 } ?: o.optLong("audio_id"),
                    name = name,
                    artists = o.optString("SingerName").ifBlank { "未知歌手" },
                    album = o.optString("AlbumName"),
                    coverUrl = o.optString("Image").replace("{size}", "400").replace("http://", "https://"),
                    durationMs = o.optLong("Duration") * 1000,
                    source = kugouSource(concept), extraId = hash + "|" + albumId
                )
            }
        }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return primary
        return runCatching {
            val body = get("http://mobilecdn.kugou.com/api/v3/search/song?format=json&keyword=${enc(keyword)}&page=1&pagesize=30&showtype=1")
            val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return@runCatching emptyList()
            (0 until info.length()).mapNotNull { i ->
                val o = info.optJSONObject(i) ?: return@mapNotNull null
                val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
                NeteaseTrack(
                    id = o.optLong("audio_id"), name = o.optString("songname"),
                    artists = o.optString("singername"), album = o.optString("album_name"),
                    coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                        .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                    durationMs = o.optLong("duration") * 1000,
                    source = kugouSource(concept), extraId = hash + "|" + o.optString("album_id")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun kugouSearchPlaylists(keyword: String, concept: Boolean = false): List<NeteasePlaylist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/special?format=json&keyword=${enc(keyword)}&page=1&pagesize=20")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = o.optLong("specialid"), name = o.optString("specialname"),
                coverUrl = o.optString("imgurl").replace("{size}", "400"),
                trackCount = o.optInt("songcount"), playCount = o.optLong("playcount"),
                source = kugouSource(concept)
            )
        }.filter { it.id > 0 }
    }.getOrDefault(emptyList())

    fun kugouSearchAlbums(keyword: String, concept: Boolean = false): List<Netease.SearchAlbum> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/album?format=json&keyword=${enc(keyword)}&page=1&pagesize=24")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            Netease.SearchAlbum(
                id = o.optLong("albumid"), name = o.optString("albumname"),
                artist = o.optString("singername"),
                coverUrl = o.optString("imgurl").replace("{size}", "400").replace("http://", "https://"),
                source = kugouSource(concept), extraId = o.optString("albumid")
            )
        }.filter { it.id > 0 && it.name.isNotBlank() }
    }.getOrDefault(emptyList())

    fun kugouSearchArtists(keyword: String, concept: Boolean = false): List<Netease.SearchArtist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/singer?format=json&keyword=${enc(keyword)}&page=1&pagesize=12")
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        val base = (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optLong("singerid"); val name = o.optString("singername")
            if (id <= 0 || name.isBlank()) null else id to name
        }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        try {
            base.map { (id, name) ->
                pool.submit<Netease.SearchArtist> {
                    val info = runCatching {
                        JSONObject(get("http://mobilecdn.kugou.com/api/v3/singer/info?format=json&singerid=$id"))
                            .optJSONObject("data")
                    }.getOrNull()
                    Netease.SearchArtist(
                        id = id, name = name,
                        avatarUrl = info?.optString("imgurl").orEmpty()
                            .replace("{size}", "400").replace("http://", "https://"),
                        albumCount = info?.optInt("albumcount") ?: 0,
                        musicCount = info?.optInt("songcount") ?: 0,
                        source = kugouSource(concept), extraId = id.toString()
                    )
                }
            }.map { it.get() }
        } finally {
            pool.shutdown()
        }
    }.getOrDefault(emptyList())

    private fun kugouInfoTracks(url: String, concept: Boolean = false): List<NeteaseTrack> = runCatching {
        val info = JSONObject(get(url)).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
            val filename = o.optString("filename")
            NeteaseTrack(
                id = o.optLong("audio_id"),
                name = o.optString("songname").ifBlank { filename.substringAfter(" - ", filename) },
                artists = o.optString("singername").ifBlank { filename.substringBefore(" - ", "") },
                album = o.optString("album_name"),
                coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                    .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                source = kugouSource(concept), extraId = hash + "|" + o.optString("album_id")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouAlbumTracks(albumId: String, concept: Boolean = false): List<NeteaseTrack> =
        kugouInfoTracks("http://mobilecdn.kugou.com/api/v3/album/song?format=json&albumid=$albumId&page=1&pagesize=100", concept)

    fun kugouArtistTracks(singerId: String, concept: Boolean = false): List<NeteaseTrack> =
        kugouInfoTracks("http://mobilecdn.kugou.com/api/v3/singer/song?format=json&singerid=$singerId&page=1&pagesize=50", concept)

    fun kugouAlbumInfo(albumId: String, concept: Boolean = false): Netease.SearchAlbum? = runCatching {
        val data = JSONObject(
            get("http://mobilecdn.kugou.com/api/v3/album/info?format=json&albumid=$albumId")
        ).optJSONObject("data") ?: return@runCatching null
        val name = data.optString("albumname").ifBlank { data.optString("album_name") }
            .ifBlank { data.optString("name") }
        if (name.isBlank()) return@runCatching null
        Netease.SearchAlbum(
            id = data.optLong("albumid").takeIf { it > 0 }
                ?: albumId.toLongOrNull() ?: albumId.hashCode().toLong(),
            name = name,
            artist = data.optString("singername").ifBlank { data.optString("author_name") },
            coverUrl = data.optString("imgurl").ifBlank { data.optString("img") }
                .replace("{size}", "400").replace("http://", "https://"),
            source = kugouSource(concept),
            extraId = albumId,
            trackCount = data.optInt("songcount").takeIf { it > 0 } ?: data.optInt("total")
        )
    }.getOrNull()

    fun kugouArtistInfo(singerId: String, concept: Boolean = false): Netease.SearchArtist? = runCatching {
        val data = JSONObject(
            get("http://mobilecdn.kugou.com/api/v3/singer/info?format=json&singerid=$singerId")
        ).optJSONObject("data") ?: return@runCatching null
        val name = data.optString("singername").ifBlank { data.optString("name") }
        if (name.isBlank()) return@runCatching null
        Netease.SearchArtist(
            id = data.optLong("singerid").takeIf { it > 0 }
                ?: singerId.toLongOrNull() ?: singerId.hashCode().toLong(),
            name = name,
            avatarUrl = data.optString("imgurl").ifBlank { data.optString("img") }
                .replace("{size}", "400").replace("http://", "https://"),
            albumCount = data.optInt("albumcount"),
            musicCount = data.optInt("songcount"),
            source = kugouSource(concept),
            extraId = singerId
        )
    }.getOrNull()

    fun sodaSearchAlbums(keyword: String): List<Netease.SearchAlbum> {
        val tracks = sodaSearch(keyword)
        return tracks.filter { it.album.isNotBlank() }
            .groupBy { it.album }
            .map { (album, list) ->
                Netease.SearchAlbum(
                    id = album.hashCode().toLong(), name = album,
                    artist = list.first().artists, coverUrl = list.first().coverUrl,
                    source = "soda", extraId = album
                )
            }
    }

    fun sodaSearchArtists(keyword: String): List<Netease.SearchArtist> {
        val tracks = sodaSearch(keyword)
        return tracks.filter { it.artists.isNotBlank() }
            .groupBy { it.artists }
            .map { (artist, list) ->
                Netease.SearchArtist(
                    id = artist.hashCode().toLong(), name = artist,
                    avatarUrl = list.first().coverUrl, albumCount = 0,
                    musicCount = list.size, source = "soda", extraId = artist
                )
            }
    }

    fun kugouRecommended(concept: Boolean = false): List<NeteasePlaylist> = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/search/special?format=json&keyword=" + enc("热门") + "&page=1&pagesize=30")
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = o.optLong("specialid"), name = o.optString("specialname"),
                coverUrl = o.optString("imgurl").replace("{size}", "400"),
                trackCount = o.optInt("songcount"), playCount = o.optLong("playcount"),
                source = kugouSource(concept)
            )
        }.filter { it.id > 0 }
    }.getOrDefault(emptyList())

    fun kugouPlaylistCover(id: Long): String = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/special/info?format=json&specialid=$id")
        val data = JSONObject(body).optJSONObject("data")
        data?.optString("imgurl").orEmpty()
            .ifBlank { data?.optString("img").orEmpty() }
            .replace("{size}", "480")
    }.getOrDefault("")

    fun kugouPlaylistTracks(id: Long, concept: Boolean = false): List<NeteaseTrack> = runCatching {
        val all = mutableListOf<NeteaseTrack>()
        var page = 1
        while (page <= 20) {
            val body = get("http://mobilecdn.kugou.com/api/v3/special/song?format=json&specialid=$id&page=$page&pagesize=500&area_code=1&version=9108&with_res_tag=1")
            val data = JSONObject(body).optJSONObject("data") ?: break
            val info = data.optJSONArray("info") ?: break
            if (info.length() == 0) break
            val total = data.optInt("total", data.optInt("songcount"))
            all += (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash"); if (hash.isBlank()) return@mapNotNull null
            val filename = o.optString("filename")
            NeteaseTrack(
                id = o.optLong("audio_id"),
                name = filename.substringAfter(" - ", filename),
                artists = filename.substringBefore(" - ", ""),
                album = o.optString("album_name"),
                coverUrl = o.optJSONObject("trans_param")?.optString("union_cover").orEmpty()
                    .ifBlank { o.optString("imgurl") }.replace("{size}", "400").replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                source = kugouSource(concept), extraId = hash + "|" + o.optString("album_id")
            )
            }
            if (info.length() < 500) break
            if (total > 0 && all.size >= total) break
            page++
        }
        all
    }.getOrDefault(emptyList())

    fun kugouSongByHash(
        hash: String, albumId: String = "", albumAudioId: Long = 0L, concept: Boolean = false
    ): NeteaseTrack? = runCatching {
        val body = get("http://mobilecdn.kugou.com/api/v3/song/info?format=json&hash=${hash.lowercase()}")
        val data = JSONObject(body).optJSONObject("data") ?: return@runCatching null
        val filename = data.optString("filename")
        val name = data.optString("songname").ifBlank { filename.substringAfter(" - ", filename) }
        if (name.isBlank()) return@runCatching null
        val resolvedAlbumId = albumId.ifBlank { data.optString("album_id") }
        NeteaseTrack(
            id = albumAudioId.takeIf { it > 0 }
                ?: data.optJSONArray("album")?.optJSONObject(0)?.optLong("album_audio_id") ?: 0L,
            name = name,
            artists = data.optString("singername").ifBlank { filename.substringBefore(" - ", "") },
            album = data.optString("album_name"),
            coverUrl = data.optString("imgurl").replace("{size}", "400")
                .replace("http://", "https://"),
            durationMs = data.optLong("duration") * 1000,
            source = kugouSource(concept),
            extraId = hash.lowercase() + "|" + resolvedAlbumId
        )
    }.getOrNull()

    fun kugouSearchMvs(keyword: String, concept: Boolean = false): List<MusicMv> = runCatching {
        val body = get(
            "http://mobilecdn.kugou.com/api/v3/search/mv?format=json&keyword=${enc(keyword)}&page=1&pagesize=30"
        )
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info")
            ?: return@runCatching emptyList()
        (0 until info.length()).mapNotNull { i ->
            val o = info.optJSONObject(i) ?: return@mapNotNull null
            val hash = o.optString("hash")
            if (hash.isBlank()) return@mapNotNull null
            MusicMv(
                id = hash, source = kugouSource(concept),
                title = o.optString("filename"),
                artist = o.optString("singername"),
                coverUrl = o.optString("imgurl").replace("{size}", "400")
                    .replace("http://", "https://"),
                durationMs = o.optLong("duration") * 1000,
                playCount = o.optLong("historyheat")
            )
        }
    }.getOrDefault(emptyList())

    fun kugouMvUrl(hash: String): String = runCatching {
        if (hash.isBlank()) return@runCatching ""
        val body = get("https://m.kugou.com/app/i/mv.php?cmd=100&hash=$hash&ismp3=1&ext=mp4")
        val mvdata = JSONObject(body).optJSONObject("mvdata") ?: return@runCatching ""
        val candidates = mutableListOf<Pair<Long, String>>()
        val keys = mvdata.keys()
        while (keys.hasNext()) {
            val item = mvdata.optJSONObject(keys.next()) ?: continue
            val url = item.optString("downurl")
                .ifBlank { item.optJSONArray("backupdownurl")?.optString(0).orEmpty() }
            if (url.startsWith("http")) candidates.add(item.optLong("bitrate") to url)
        }
        val picked = candidates.filter { it.first in 1..2_600_000L }.maxByOrNull { it.first }
            ?: candidates.minByOrNull { it.first }
        picked?.second.orEmpty().replace("http://", "https://")
    }.getOrDefault("")

    fun kugouPlayUrl(extraId: String, concept: Boolean = false): Pair<String?, String> {
        val hash = extraId.substringBefore("|")
        val albumId = extraId.substringAfter("|", "")
        val cookie = if (concept) kugouConceptCookie else kugouCookie
        val fields = cookieFields(cookie)
        val loggedIn = fields["token"].orEmpty().isNotBlank()
        val name = kugouName(concept)
        if (loggedIn && concept) {
            val uid = fields["userid"].orEmpty().ifBlank { "0" }
            val mid = fields["KUGOU_API_MID"]?.takeIf { it.isNotBlank() }
                ?: fields["kg_mid"]?.takeIf { it.isNotBlank() } ?: "-"
            for ((quality, label) in listOf("flac" to "酷狗概念版 · 无损", "320" to "酷狗概念版 · 320k", "128" to "酷狗概念版")) {
                val url = runCatching {
                    val key = md5Hex("${hash.lowercase()}57ae12eb6890223e355ccfcb74edf70d$KUGOU_CONCEPT_APPID$mid$uid")
                    val root = kugouSignedGet(
                        "https://tracker.kugou.com/v5/url",
                        linkedMapOf(
                            "userid" to uid, "token" to fields["token"].orEmpty(),
                            "hash" to hash.lowercase(), "key" to key,
                            "quality" to quality, "pid" to "2", "behavior" to "play",
                            "vipType" to "6", "version" to KUGOU_CONCEPT_CLIENTVER
                        ), fields, concept = true
                    )
                    root.optJSONArray("url")?.optString(0).orEmpty()
                        .ifBlank { root.optString("url") }
                }.getOrDefault("")
                if (url.startsWith("http")) return url to label
            }
        }
        if (loggedIn) {
            val extra = if (concept) linkedMapOf(
                "r" to "play/getdata", "hash" to hash, "album_id" to albumId,
                "platid" to "4",
                "userid" to fields["userid"].orEmpty(), "token" to fields["token"].orEmpty()
            ) else linkedMapOf(
                "r" to "play/getdata", "hash" to hash, "album_id" to albumId,
                "platid" to "4", "srcappid" to "2919",
                "userid" to fields["userid"].orEmpty(), "token" to fields["token"].orEmpty()
            )
            val signed = runCatching {
                val root = kugouSignedGet(
                    "https://wwwapi.kugou.com/yy/index.php", extra, fields, concept = concept
                )
                root.optJSONObject("data")?.optString("play_url").orEmpty()
            }.getOrDefault("")
            if (signed.isNotBlank()) return signed to name
        }
        if (concept) {
            val mobile = runCatching {
                val body = get("https://m.kugou.com/app/i/getSongInfo.php?cmd=playInfo&hash=$hash")
                val o = JSONObject(body)
                o.optString("url").ifBlank { o.optString("backup_url") }
            }.getOrDefault("")
            if (mobile.startsWith("http")) return mobile to name
        }
        return runCatching {
            val mid = fields["kg_mid"]?.takeIf { it.isNotBlank() } ?: "zyMusic"
            val cookieHeader = if (loggedIn) cookie else "kg_mid=zyMusic"
            val body = get(
                "https://wwwapi.kugou.com/yy/index.php?r=play/getdata&hash=$hash&album_id=$albumId&mid=$mid&platid=4",
                mapOf("Cookie" to cookieHeader)
            )
            val data = JSONObject(body).optJSONObject("data")
            val url = data?.optString("play_url").orEmpty()
            if (url.isNotBlank()) url to name
            else null to if (loggedIn) "${name}拿不到播放地址（可能需会员或版权受限）" else "${name}拿不到播放地址（可能需登录/会员，请在设置-音源扫码登录${name}）"
        }.getOrElse { null to "${name}播放请求失败：${it.message}" }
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


    // ---------- 酷我 ----------
    private fun kuwoField(chunk: String, key: String): String {
        val m = Regex("'" + key + "':'((?:[^'\\]|\\.)*)'").find(chunk)
            ?: Regex("\"" + key + "\":\"((?:[^\"\\]|\\.)*)\"").find(chunk)
            ?: return ""
        return m.groupValues[1]
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("\\/", "/")
            .replace(Regex("&#(\\d+);")) { it.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }
            .trim()
    }

    private fun kuwoChunks(body: String, listKey: String): List<String> {
        val start = body.indexOf("'$listKey':[")
        if (start < 0) return emptyList()
        return body.substring(start).split("},{")
            .map { it.trim().trim('[', ']', '{', '}') }
            .filter { it.contains("':'") }
    }

    private fun kuwoSearchRaw(keyword: String, ft: String, rn: Int = 30): String = runCatching {
        get(
            "https://search.kuwo.cn/r.s?all=${enc(keyword)}&ft=$ft&itemset=web_2013&client=kt&pn=0&rn=$rn" +
                "&rformat=json&encoding=utf8&vermerge=1&mobi=1&vipver=MUSIC_9.0.5.0_W1",
            if (kuwoCookie.isNotBlank()) mapOf("Cookie" to kuwoCookie) else emptyMap()
        )
    }.getOrDefault("")

    private fun kuwoTrackFromChunk(chunk: String): NeteaseTrack? {
        val rid = kuwoField(chunk, "DC_TARGETID").ifBlank { kuwoField(chunk, "MUSICRID").substringAfter("_") }
        val name = kuwoField(chunk, "SONGNAME").ifBlank { kuwoField(chunk, "NAME") }
        if (rid.isBlank() || rid == "0" || name.isBlank()) return null
        val pic = kuwoField(chunk, "hts_MVPIC").ifBlank { kuwoField(chunk, "MVPIC") }
            .ifBlank { kuwoField(chunk, "PICPATH").let { if (it.isBlank()) "" else "https://img1.kuwo.cn/star/albumcover/$it" } }
        return NeteaseTrack(
            id = rid.toLongOrNull() ?: 0L, name = name,
            artists = kuwoField(chunk, "ARTIST").ifBlank { "未知歌手" },
            album = kuwoField(chunk, "ALBUM"),
            coverUrl = pic.replace("http://", "https://"),
            durationMs = (kuwoField(chunk, "DURATION").toLongOrNull() ?: 0L) * 1000,
            source = "kuwo", extraId = rid
        )
    }

    fun kuwoSearch(keyword: String): List<NeteaseTrack> =
        kuwoChunks(kuwoSearchRaw(keyword, "music"), "abslist").mapNotNull { kuwoTrackFromChunk(it) }.distinctBy { it.extraId }

    fun kuwoSearchPlaylists(keyword: String): List<NeteasePlaylist> =
        kuwoChunks(kuwoSearchRaw(keyword, "playlist", 24), "abslist").mapNotNull { chunk ->
            val id = kuwoField(chunk, "playlistid").toLongOrNull() ?: return@mapNotNull null
            val name = kuwoField(chunk, "name")
            if (name.isBlank()) return@mapNotNull null
            NeteasePlaylist(id, name,
                kuwoField(chunk, "hts_pic").ifBlank { kuwoField(chunk, "pic") }.replace("http://", "https://"),
                kuwoField(chunk, "songnum").toIntOrNull() ?: 0,
                kuwoField(chunk, "playcnt").toLongOrNull() ?: 0L, source = "kuwo")
        }.distinctBy { it.id }

    fun kuwoSearchAlbums(keyword: String): List<Netease.SearchAlbum> =
        kuwoChunks(kuwoSearchRaw(keyword, "album", 24), "albumlist").mapNotNull { chunk ->
            val id = kuwoField(chunk, "albumid").toLongOrNull() ?: return@mapNotNull null
            val name = kuwoField(chunk, "name")
            if (name.isBlank()) return@mapNotNull null
            Netease.SearchAlbum(id, name, kuwoField(chunk, "artist"),
                kuwoField(chunk, "hts_img").ifBlank { kuwoField(chunk, "img") }.replace("http://", "https://"),
                source = "kuwo", extraId = id.toString())
        }.distinctBy { it.id }

    fun kuwoSearchArtists(keyword: String): List<Netease.SearchArtist> =
        kuwoChunks(kuwoSearchRaw(keyword, "artist", 24), "abslist").mapNotNull { chunk ->
            val id = kuwoField(chunk, "ARTISTID").toLongOrNull() ?: return@mapNotNull null
            val name = kuwoField(chunk, "ARTIST")
            if (name.isBlank()) return@mapNotNull null
            val picPath = kuwoField(chunk, "PICPATH")
            Netease.SearchArtist(id, name,
                if (picPath.isBlank()) "" else "https://img1.kuwo.cn/star/starheads/$picPath",
                kuwoField(chunk, "ALBUMNUM").toIntOrNull() ?: 0,
                kuwoField(chunk, "SONGNUM").toIntOrNull() ?: 0,
                source = "kuwo", extraId = id.toString())
        }.distinctBy { it.id }

    fun kuwoRecommended(): List<NeteasePlaylist> = runCatching {
        val body = get(
            "https://wapi.kuwo.cn/api/pc/classify/playlist/getRcmPlayList?loginUid=0&loginSid=0&appUid=76039576&pn=1&rn=30&order=hot",
            if (kuwoCookie.isNotBlank()) mapOf("Cookie" to kuwoCookie) else emptyMap()
        )
        val arr = JSONObject(body).optJSONObject("data")?.optJSONArray("data") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").toLongOrNull() ?: return@mapNotNull null
            NeteasePlaylist(id, o.optString("name"), o.optString("img").replace("http://", "https://"),
                o.optString("total").toIntOrNull() ?: 0,
                o.optString("listencnt").toLongOrNull() ?: 0L, source = "kuwo")
        }.filter { it.name.isNotBlank() }
    }.getOrDefault(emptyList())

    fun kuwoPlaylistTracks(id: Long): List<NeteaseTrack> = runCatching {
        val all = mutableListOf<NeteaseTrack>()
        var pn = 0
        while (pn < 40) {
            val body = get(
                "https://nplserver.kuwo.cn/pl.svc?op=getlistinfo&pid=$id&pn=$pn&rn=500&encode=utf8&keyset=pl2012&identity=kuwo&pcmp4=1&vipver=MUSIC_9.0.5.0_W1&newver=1",
                if (kuwoCookie.isNotBlank()) mapOf("Cookie" to kuwoCookie) else emptyMap()
            )
            val root = JSONObject(body)
            val arr = root.optJSONArray("musiclist") ?: break
            if (arr.length() == 0) break
            val total = root.optString("total").toIntOrNull() ?: root.optInt("total")
            all += (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val rid = o.optString("id").ifBlank { o.optString("musicrid").substringAfter("_") }
            val name = o.optString("name")
            if (rid.isBlank() || name.isBlank()) return@mapNotNull null
            NeteaseTrack(rid.toLongOrNull() ?: 0L, name,
                o.optString("artist").ifBlank { "未知歌手" }, o.optString("album"),
                o.optString("albumpic").replace("http://", "https://"),
                (o.optString("duration").toLongOrNull() ?: 0L) * 1000,
                source = "kuwo", extraId = rid)
            }
            if (arr.length() < 500) break
            if (total > 0 && all.size >= total) break
            pn++
        }
        all
    }.getOrDefault(emptyList())

    fun kuwoAlbumTracks(albumName: String, artist: String): List<NeteaseTrack> {
        val list = kuwoSearch(listOf(albumName, artist).filter { it.isNotBlank() }.joinToString(" "))
        return list.filter { it.album.contains(albumName, true) || albumName.contains(it.album, true) }.ifEmpty { list }
    }

    fun kuwoArtistTracks(artistName: String): List<NeteaseTrack> =
        kuwoSearch(artistName).filter { it.artists.contains(artistName, true) }.ifEmpty { kuwoSearch(artistName) }

    private fun kuwoWwwTrack(o: JSONObject, fallbackAlbum: String = "", fallbackArtist: String = ""): NeteaseTrack? {
        val rid = o.optString("rid").ifBlank { o.optString("id") }
            .ifBlank { o.optString("musicrid").substringAfter("_") }
            .ifBlank { o.optString("musicId") }
        val name = o.optString("name").ifBlank { o.optString("title") }
            .ifBlank { o.optString("songName") }
        if (rid.isBlank() || rid == "0" || name.isBlank()) return null
        val duration = o.optString("duration").toLongOrNull() ?: o.optLong("duration")
        return NeteaseTrack(
            id = rid.toLongOrNull() ?: 0L,
            name = name,
            artists = o.optString("artist").ifBlank { fallbackArtist }.ifBlank { "未知歌手" },
            album = o.optString("album").ifBlank { fallbackAlbum },
            coverUrl = o.optString("pic").ifBlank { o.optString("albumpic") }
                .ifBlank { o.optString("img") }.replace("http://", "https://"),
            durationMs = if (duration in 1..9999) duration * 1000 else duration,
            source = "kuwo",
            extraId = rid
        )
    }

    fun kuwoAlbumDetail(albumId: String): Pair<Netease.SearchAlbum?, List<NeteaseTrack>> {
        if (albumId.isBlank()) return null to emptyList()
        var info: Netease.SearchAlbum? = null
        var tracks: List<NeteaseTrack> = emptyList()
        for (base in listOf("https://www.kuwo.cn/api/www", "https://wapi.kuwo.cn/api/pc")) {
            if (info == null) {
                info = runCatching {
                    val root = JSONObject(
                        get("$base/album/albumInfo?albumId=$albumId&httpsStatus=1&reqId=zymusic", kuwoHeaders())
                    )
                    val data = root.optJSONObject("data") ?: return@runCatching null
                    val name = data.optString("name").ifBlank { data.optString("album") }
                        .ifBlank { data.optString("title") }
                    if (name.isBlank()) return@runCatching null
                    Netease.SearchAlbum(
                        id = albumId.toLongOrNull() ?: albumId.hashCode().toLong(),
                        name = name,
                        artist = data.optString("artist").ifBlank { data.optString("artistName") },
                        coverUrl = data.optString("pic").ifBlank { data.optString("img") }
                            .ifBlank { data.optString("albumpic") }
                            .replace("http://", "https://"),
                        source = "kuwo",
                        extraId = albumId,
                        trackCount = data.optString("musicNum").toIntOrNull()
                            ?: data.optInt("musicNum").takeIf { it > 0 }
                            ?: data.optString("total").toIntOrNull() ?: 0
                    )
                }.getOrNull()
            }
            if (tracks.isEmpty()) {
                tracks = runCatching {
                    val root = JSONObject(
                        get(
                            "$base/album/albumMusicList?albumId=$albumId&pn=1&rn=100" +
                                "&httpsStatus=1&reqId=zymusic",
                            kuwoHeaders()
                        )
                    )
                    findObjectArray(root, "musicList", "musiclist", "list", "data")
                        .mapNotNull { kuwoWwwTrack(it, info?.name.orEmpty(), info?.artist.orEmpty()) }
                        .distinctBy { it.extraId }
                }.getOrDefault(emptyList())
            }
            if (info != null && tracks.isNotEmpty()) break
        }
        if (info == null && tracks.isNotEmpty()) {
            val first = tracks.first()
            if (first.album.isNotBlank()) {
                info = Netease.SearchAlbum(
                    id = albumId.toLongOrNull() ?: albumId.hashCode().toLong(),
                    name = first.album,
                    artist = first.artists,
                    coverUrl = first.coverUrl,
                    source = "kuwo",
                    extraId = albumId,
                    trackCount = tracks.size
                )
            }
        }
        return info to tracks
    }

    fun kuwoArtistDetail(artistId: String): Pair<Netease.SearchArtist?, List<NeteaseTrack>> {
        if (artistId.isBlank()) return null to emptyList()
        var info: Netease.SearchArtist? = null
        var tracks: List<NeteaseTrack> = emptyList()
        for (base in listOf("https://www.kuwo.cn/api/www", "https://wapi.kuwo.cn/api/pc")) {
            if (info == null) {
                info = runCatching {
                    val root = JSONObject(
                        get("$base/artist/artistInfo?artistId=$artistId&httpsStatus=1&reqId=zymusic", kuwoHeaders())
                    )
                    val data = root.optJSONObject("data") ?: return@runCatching null
                    val name = data.optString("name").ifBlank { data.optString("artist") }
                        .ifBlank { data.optString("title") }
                    if (name.isBlank()) return@runCatching null
                    Netease.SearchArtist(
                        id = artistId.toLongOrNull() ?: artistId.hashCode().toLong(),
                        name = name,
                        avatarUrl = data.optString("pic").ifBlank { data.optString("img") }
                            .ifBlank { data.optString("avatar") }
                            .replace("http://", "https://"),
                        albumCount = data.optString("albumNum").toIntOrNull()
                            ?: data.optInt("albumNum"),
                        musicCount = data.optString("musicNum").toIntOrNull()
                            ?: data.optInt("musicNum").takeIf { it > 0 }
                            ?: data.optString("songNum").toIntOrNull() ?: 0,
                        source = "kuwo",
                        extraId = artistId
                    )
                }.getOrNull()
            }
            if (tracks.isEmpty()) {
                tracks = runCatching {
                    val root = JSONObject(
                        get(
                            "$base/artist/artistMusic?artistId=$artistId&pn=1&rn=100" +
                                "&httpsStatus=1&reqId=zymusic",
                            kuwoHeaders()
                        )
                    )
                    findObjectArray(root, "musicList", "musiclist", "list", "data")
                        .mapNotNull { kuwoWwwTrack(it, "", info?.name.orEmpty()) }
                        .distinctBy { it.extraId }
                }.getOrDefault(emptyList())
            }
            if (info != null && tracks.isNotEmpty()) break
        }
        if (info == null && tracks.isNotEmpty()) {
            val first = tracks.first()
            if (first.artists.isNotBlank() && first.artists != "未知歌手") {
                info = Netease.SearchArtist(
                    id = artistId.toLongOrNull() ?: artistId.hashCode().toLong(),
                    name = first.artists.substringBefore(" / "),
                    avatarUrl = first.coverUrl,
                    albumCount = 0,
                    musicCount = tracks.size,
                    source = "kuwo",
                    extraId = artistId
                )
            }
        }
        return info to tracks
    }

    fun kuwoPlayUrl(extraId: String): Pair<String?, String> {
        val rid = extraId.substringBefore("|").trim()
        if (rid.isBlank()) return null to "酷我缺少歌曲 ID"
        for (format in listOf("mp3", "aac|mp3")) {
            val url = runCatching {
                get("http://antiserver.kuwo.cn/anti.s?format=$format&rid=MUSIC_$rid&type=convert_url&response=url",
                    if (kuwoCookie.isNotBlank()) mapOf("Cookie" to kuwoCookie) else emptyMap()).trim()
            }.getOrDefault("")
            if (url.startsWith("http")) return url to "酷我"
        }
        return null to if (kuwoCookie.isBlank()) "酷我拿不到播放地址，请在设置-音源登录酷我后重试"
        else "酷我拿不到播放地址（可能需会员或版权受限）"
    }

    fun kuwoLyrics(extraId: String, title: String, artist: String): List<Netease.LyricLine> {
        val rid = extraId.substringBefore("|").trim()
        val direct = runCatching {
            val body = get("https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=$rid&httpsStatus=1")
            val arr = JSONObject(body.substring(body.indexOf('{'))).optJSONObject("data")?.optJSONArray("lrclist")
                ?: return@runCatching emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = o.optString("lineLyric").trim()
                val sec = o.optString("time").toDoubleOrNull() ?: return@mapNotNull null
                if (text.isBlank()) null else Netease.LyricLine((sec * 1000).toLong(), text)
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
        return direct.ifEmpty { BuiltinSource.fetchLyrics(title, artist) }
    }

    fun kuwoUserPlaylists(): List<NeteasePlaylist> {
        if (kuwoCookie.isBlank()) return emptyList()
        val fields = cookieFields(kuwoCookie)
        val uid = listOf("uid", "userid", "userId", "loginUid", "kw_uid", "kwuid", "user_id", "login_uid")
            .firstNotNullOfOrNull { fields[it]?.filter { c -> c.isDigit() }?.takeIf { v -> v.isNotBlank() && v != "0" } }
            ?: Regex("(?:uid|userid)[^0-9]{0,4}(\\d{4,})").find(kuwoCookie)?.groupValues?.get(1)
            ?: return emptyList()
        val merged = linkedMapOf<Long, NeteasePlaylist>()
        for (op in listOf("getlistbyuid", "getuserlist")) {
            runCatching {
                val body = get(
                    "https://nplserver.kuwo.cn/pl.svc?op=$op&uid=$uid&pn=0&rn=200&encode=utf8&keyset=pl2012&identity=kuwo&pcmp4=1&vipver=MUSIC_9.0.5.0_W1&newver=1",
                    mapOf("Cookie" to kuwoCookie)
                )
                val arr = JSONObject(body).optJSONArray("plist") ?: return@runCatching
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optLong("id")
                    val title = o.optString("title").trim()
                    if (id <= 0L || title.isBlank()) continue
                    if (o.optInt("hidden") == 1) continue
                    if (o.optString("type") == "ORDER") continue
                    if (o.optString("uid").isNotBlank() && o.optString("uid") != uid) continue
                    val pic = o.optString("pic").replace("http://", "https://")
                    val existing = merged[id]
                    if (existing == null || (existing.coverUrl.isBlank() && pic.isNotBlank())) {
                        merged[id] = NeteasePlaylist(
                            id, title, pic,
                            o.optInt("musicnum"), o.optLong("playnum"), source = "kuwo"
                        )
                    }
                }
            }
        }
        return merged.values.sortedWith(
            compareByDescending<NeteasePlaylist> { it.name.contains("喜欢") }.thenByDescending { it.trackCount }
        )
    }

    // ---------- 汽水音乐（搜索 + 加密流播放） ----------
    fun sodaSearch(keyword: String): List<NeteaseTrack> {
        val viaVolc = runCatching {
            val body = get(
                "https://api-vehicle.volcengine.com/v2/search/type?keyword=${enc(keyword)}" +
                    "&search_type=music&limit=30&real_offset=0&search_source=qishui",
                mapOf("User-Agent" to "SongguoMusic")
            )
            val list = JSONObject(body).optJSONObject("data")?.optJSONArray("list")
                ?: return@runCatching emptyList()
            (0 until list.length()).mapNotNull { i ->
                val o = list.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("item_id"); if (id.isBlank()) return@mapNotNull null
                NeteaseTrack(
                    id = 0, name = o.optString("title"),
                    artists = o.optJSONObject("author_info")?.optString("name").orEmpty(),
                    album = "", coverUrl = o.optString("cover_url"),
                    durationMs = o.optLong("duration") * 1000, source = "soda",
                    extraId = id
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
        if (viaVolc.isNotEmpty()) return viaVolc
        return runCatching {
            val body = get(
                "https://api.qishui.com/luna/pc/search/track?q=${enc(keyword)}&aid=386088&device_platform=web",
                mapOf("Referer" to "https://www.qishui.com/", "Cookie" to sodaCookie)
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
    }

    private data class SodaCandidate(
        val stream: SodaStream, val bitrate: Long, val durationMs: Long
    )

    private fun sodaCandidates(url: String, withCookie: Boolean): Pair<List<SodaCandidate>, Long> {
        val headers = mutableMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36",
            "Referer" to "https://www.qishui.com/"
        )
        if (withCookie && sodaCookie.isNotBlank()) headers["Cookie"] = sodaCookie
        val root = JSONObject(get(url, headers))
        val tp = root.optJSONObject("track_player")
            ?: root.optJSONObject("seo_track")?.optJSONObject("track_player")
            ?: return emptyList<SodaCandidate>() to 0L
        val track = root.optJSONObject("track")
            ?: root.optJSONObject("seo_track")?.optJSONObject("track")
        val trackDurationMs = track?.optLong("duration") ?: 0L
        val rawModel = tp.opt("video_model")
        val model = when (rawModel) {
            is JSONObject -> rawModel
            is String -> runCatching { JSONObject(rawModel) }.getOrNull()
            else -> null
        } ?: return emptyList<SodaCandidate>() to trackDurationMs
        val videoDurationMs = (model.optDouble("video_duration", 0.0) * 1000).toLong()
        val preview = tp.optLong("video_model_type") == 2L ||
            (trackDurationMs > 0 && videoDurationMs > 0 && videoDurationMs < trackDurationMs - 10_000)
        val rows = mutableListOf<JSONObject>()
        when (val list = model.opt("video_list")) {
            is org.json.JSONArray -> for (i in 0 until list.length()) {
                list.optJSONObject(i)?.let { rows.add(it) }
            }
            is JSONObject -> {
                val keys = list.keys()
                while (keys.hasNext()) list.optJSONObject(keys.next())?.let { rows.add(it) }
            }
        }
        val out = rows.mapNotNull { row ->
            val meta = row.optJSONObject("video_meta") ?: return@mapNotNull null
            val codec = meta.optString("codec_type").lowercase()
            if (codec !in listOf("aac", "mp3", "flac")) return@mapNotNull null
            val streamUrl = row.optString("main_url").ifBlank { row.optString("backup_url") }
            if (!streamUrl.startsWith("https://")) return@mapNotNull null
            val encInfo = row.optJSONObject("encrypt_info")
            val kid = encInfo?.optString("kid").orEmpty()
            val spade = encInfo?.optString("spade_a").orEmpty()
            val method = encInfo?.optString("encryption_method").orEmpty()
            val encrypted = encInfo?.optBoolean("encrypt") == true &&
                method.equals("cenc-aes-ctr", ignoreCase = true) &&
                kid.isNotBlank() && spade.isNotBlank()
            if (encInfo != null && encInfo.optBoolean("encrypt") && !encrypted) return@mapNotNull null
            SodaCandidate(
                stream = SodaStream(
                    url = streamUrl,
                    kidHex = if (encrypted) kid else "",
                    spadeA = if (encrypted) spade else "",
                    label = if (preview) "汽水音乐 · 试听" else "汽水音乐",
                    preview = preview
                ),
                bitrate = meta.optLong("bitrate"),
                durationMs = videoDurationMs
            )
        }
        return out to trackDurationMs
    }

    fun sodaResolve(extraId: String): Pair<SodaStream?, String> {
        if (extraId.isBlank()) return null to "汽水音乐缺少曲目标识"
        val id = enc(extraId)
        val attempts = listOf(
            "https://api.qishui.com/luna/track?device_platform=web&track_id=$id&aid=386088&media_type=track" to true,
            "https://api.qishui.com/luna/h5/track_v2?device_platform=web&track_id=$id&id=$id" to true,
            "https://api.qishui.com/luna/h5/seo_track?device_platform=web&track_id=$id&id=$id" to true
        )
        var previewBest: SodaCandidate? = null
        var lastError = ""
        for ((url, withCookie) in attempts) {
            val (candidates, _) = runCatching { sodaCandidates(url, withCookie) }
                .getOrElse { lastError = it.message.orEmpty(); emptyList<SodaCandidate>() to 0L }
            if (candidates.isEmpty()) continue
            val full = candidates.filter { !it.stream.preview }
            if (full.isNotEmpty()) {
                val best = full.maxWithOrNull(
                    compareBy<SodaCandidate> { it.bitrate }.thenBy { it.stream.encrypted }
                )!!
                return best.stream to best.stream.label
            }
            val bestPreview = candidates.maxWithOrNull(
                compareBy<SodaCandidate> { !it.stream.encrypted }.thenBy { it.bitrate }
            )!!
            if (previewBest == null || bestPreview.bitrate > previewBest!!.bitrate) {
                previewBest = bestPreview
            }
            if (sodaCookie.isNotBlank()) continue else break
        }
        previewBest?.let { return it.stream to it.stream.label }
        return null to if (sodaCookie.isBlank()) {
            "汽水音乐拿不到播放地址，请在设置-音源登录汽水音乐后重试"
        } else {
            "汽水音乐拿不到播放地址（可能需会员或版权受限）" +
                if (lastError.isNotBlank()) "：$lastError" else ""
        }
    }

    fun sodaPlayUrl(extraId: String): Pair<String?, String> {
        val (stream, label) = sodaResolve(extraId)
        return stream?.url to label
    }

    fun sodaLyrics(extraId: String): List<Netease.LyricLine> = runCatching {
        if (extraId.isBlank()) return emptyList()
        val headers = mutableMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36",
            "Referer" to "https://www.qishui.com/"
        )
        if (sodaCookie.isNotBlank()) headers["Cookie"] = sodaCookie
        val body = get(
            "https://api.qishui.com/luna/track?device_platform=web&track_id=${enc(extraId)}&aid=386088&media_type=track",
            headers
        )
        val content = JSONObject(body).optJSONObject("lyric")?.optString("content").orEmpty()
        if (content.isBlank()) return emptyList()
        val lineRegex = Regex("""\[(\d+),(\d+)]""")
        val sylRegex = Regex("""<(\d+),(\d+),\d+>([^<]*)""")
        val lines = content.lines().mapNotNull { raw ->
            val m = lineRegex.find(raw) ?: return@mapNotNull null
            val start = m.groupValues[1].toLong()
            val rest = raw.substring(m.range.last + 1)
            val syllables = sylRegex.findAll(rest).mapNotNull { sm ->
                val text = sm.groupValues[3]
                if (text.isEmpty()) null else Netease.LyricSyllable(
                    text = text,
                    startMs = start + sm.groupValues[1].toLong(),
                    endMs = start + sm.groupValues[1].toLong() + sm.groupValues[2].toLong()
                )
            }.toList()
            val text = if (syllables.isNotEmpty()) syllables.joinToString("") { it.text }.trim()
                else rest.replace(Regex("""<[^>]*>"""), "").trim()
            if (text.isBlank()) null
            else Netease.LyricLine(timeMs = start, text = text, syllables = syllables)
        }.sortedBy { it.timeMs }
        if (lines.isNotEmpty()) lines else parseLrc(content)
    }.getOrDefault(emptyList())

    // ---------- 首页分区（酷狗 / 酷我 / 汽水） ----------
    private fun jsonObjects(arr: org.json.JSONArray?): List<JSONObject> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    }

    private fun findObjectArray(root: JSONObject, vararg keys: String): List<JSONObject> {
        for (key in keys) {
            val list = jsonObjects(root.optJSONArray(key))
            if (list.isNotEmpty()) return list
        }
        val data = root.optJSONObject("data")
        if (data != null) {
            for (key in keys) {
                val list = jsonObjects(data.optJSONArray(key))
                if (list.isNotEmpty()) return list
            }
            val nested = data.optJSONObject("data")
            if (nested != null) {
                for (key in keys) {
                    val list = jsonObjects(nested.optJSONArray(key))
                    if (list.isNotEmpty()) return list
                }
            }
        }
        val dataList = jsonObjects(root.optJSONArray("data"))
        if (dataList.isNotEmpty()) return dataList
        return emptyList()
    }

    private fun kugouPlaylistFrom(o: JSONObject, concept: Boolean = false): NeteasePlaylist? {
        val id = o.optLong("specialid").takeIf { it > 0 }
            ?: o.optLong("global_specialid").takeIf { it > 0 }
            ?: o.optLong("id")
        val name = o.optString("specialname").ifBlank { o.optString("name") }
            .ifBlank { o.optString("title") }
        if (id <= 0 || name.isBlank()) return null
        return NeteasePlaylist(
            id = id, name = name,
            coverUrl = o.optString("imgurl").ifBlank { o.optString("img") }
                .ifBlank { o.optString("cover") }.replace("{size}", "400")
                .replace("http://", "https://"),
            trackCount = o.optInt("songcount").takeIf { it > 0 }
                ?: o.optInt("count").takeIf { it > 0 } ?: o.optInt("total"),
            playCount = o.optLong("playcount").takeIf { it > 0 } ?: o.optLong("play_count"),
            source = kugouSource(concept)
        )
    }

    private fun kugouPlaylistList(urls: List<String>, concept: Boolean = false): List<NeteasePlaylist> {
        for (url in urls) {
            val list = runCatching {
                findObjectArray(JSONObject(get(url)), "info", "list", "special_list", "specials")
                    .mapNotNull { kugouPlaylistFrom(it, concept) }.distinctBy { it.id }
            }.getOrDefault(emptyList())
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    fun kugouHomeSections(concept: Boolean = false): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val urls = listOf(
                "http://mobilecdn.kugou.com/api/v3/rank/list?format=json&with_res_tag=1",
                "http://mobilecdn.kugou.com/api/v3/rank/list?format=json"
            )
            var ranks = emptyList<NeteasePlaylist>()
            for (url in urls) {
                ranks = runCatching {
                    findObjectArray(JSONObject(get(url)), "info", "list", "rank_list")
                        .mapNotNull { o ->
                            val rankId = o.optLong("rankid").takeIf { it > 0 } ?: o.optLong("id")
                            val name = o.optString("rankname").ifBlank { o.optString("name") }
                                .ifBlank { o.optString("title") }
                            if (rankId <= 0 || name.isBlank()) return@mapNotNull null
                            NeteasePlaylist(
                                id = rankId, name = name,
                                coverUrl = o.optString("imgurl").ifBlank { o.optString("img") }
                                    .ifBlank { o.optString("cover") }.replace("{size}", "400")
                                    .replace("http://", "https://"),
                                trackCount = o.optInt("songcount").takeIf { it > 0 } ?: o.optInt("count"),
                                playCount = o.optLong("playcount"), source = kugouSource(concept),
                                extraId = "hub:rank:$rankId"
                            )
                        }.distinctBy { it.extraId }
                }.getOrDefault(emptyList())
                if (ranks.isNotEmpty()) break
            }
            if (ranks.isNotEmpty()) sections.add("${kugouName(concept)} · 排行榜" to ranks)
        }
        runCatching {
            val tagUrls = listOf(
                "http://mobilecdn.kugou.com/api/v3/tag/list?format=json&with_res_tag=1",
                "http://mobilecdn.kugou.com/api/v3/tag/list?format=json",
                "http://mobilecdn.kugou.com/api/v3/category/list?format=json"
            )
            var tags = emptyList<Pair<Long, String>>()
            for (url in tagUrls) {
                tags = runCatching {
                    findObjectArray(JSONObject(get(url)), "info", "list", "tag_list", "tags")
                        .flatMap { o ->
                            val children = jsonObjects(o.optJSONArray("children"))
                                .ifEmpty { jsonObjects(o.optJSONArray("list")) }
                            if (children.isNotEmpty()) children else listOf(o)
                        }
                        .mapNotNull { o ->
                            val tagId = o.optLong("tagid").takeIf { it > 0 }
                                ?: o.optLong("categoryid").takeIf { it > 0 } ?: o.optLong("id")
                            val name = o.optString("tagname").ifBlank { o.optString("name") }
                                .ifBlank { o.optString("title") }
                            if (tagId <= 0 || name.isBlank()) null else tagId to name
                        }.distinctBy { it.first }
                }.getOrDefault(emptyList())
                if (tags.isNotEmpty()) break
            }
            var added = 0
            for ((tagId, tagName) in tags.take(5)) {
                val playlists = kugouPlaylistList(listOf(
                    "http://mobilecdn.kugou.com/api/v3/tag/special?format=json&tagid=$tagId&page=1&pagesize=20",
                    "http://mobilecdn.kugou.com/api/v3/special/tag?format=json&tagid=$tagId&page=1&pagesize=20",
                    "http://mobilecdn.kugou.com/api/v3/category/special?format=json&categoryid=$tagId&page=1&pagesize=20"
                ), concept)
                if (playlists.isNotEmpty()) {
                    sections.add("${kugouName(concept)} · $tagName" to playlists)
                    added++
                }
            }
            if (added == 0) {
                for ((_, tagName) in tags.take(3)) {
                    val playlists = runCatching { kugouSearchPlaylists(tagName, concept) }
                        .getOrDefault(emptyList())
                    if (playlists.isNotEmpty()) sections.add("${kugouName(concept)} · $tagName" to playlists)
                }
            }
        }
        runCatching {
            val urls = listOf(
                "http://mobilecdn.kugou.com/api/v3/theme/list?format=json&page=1&pagesize=20",
                "http://mobilecdn.kugou.com/api/v3/special/theme?format=json&page=1&pagesize=20",
                "http://mobilecdn.kugou.com/api/v3/theme/special?format=json&page=1&pagesize=20"
            )
            var themes = emptyList<NeteasePlaylist>()
            for (url in urls) {
                themes = runCatching {
                    findObjectArray(JSONObject(get(url)), "info", "list", "theme_list", "themes")
                        .mapNotNull { o ->
                            kugouPlaylistFrom(o, concept)?.let { return@mapNotNull it }
                            val themeId = o.optLong("themeid").takeIf { it > 0 } ?: o.optLong("id")
                            val name = o.optString("themename").ifBlank { o.optString("name") }
                                .ifBlank { o.optString("title") }
                            if (themeId <= 0 || name.isBlank()) return@mapNotNull null
                            NeteasePlaylist(
                                id = themeId, name = name,
                                coverUrl = o.optString("imgurl").ifBlank { o.optString("img") }
                                    .ifBlank { o.optString("theme_img") }
                                    .ifBlank { o.optString("cover") }.replace("{size}", "400")
                                    .replace("http://", "https://"),
                                trackCount = o.optInt("songcount").takeIf { it > 0 } ?: o.optInt("count"),
                                playCount = o.optLong("playcount"), source = kugouSource(concept),
                                extraId = "hub:theme:$themeId"
                            )
                        }.distinctBy { it.extraId.ifBlank { it.id.toString() } }
                }.getOrDefault(emptyList())
                if (themes.isNotEmpty()) break
            }
            if (themes.isNotEmpty()) sections.add("${kugouName(concept)} · 主题歌单" to themes)
        }
        runCatching {
            var recommended = kugouPlaylistList(listOf(
                "http://mobilecdn.kugou.com/api/v3/special/recommend?format=json&page=1&pagesize=30",
                "http://mobilecdn.kugou.com/api/v3/recommend/special?format=json&page=1&pagesize=30",
                "http://mobilecdn.kugou.com/api/v3/special/list?format=json&page=1&pagesize=30"
            ), concept)
            if (recommended.isEmpty()) recommended = kugouRecommended(concept)
            if (recommended.isNotEmpty()) sections.add("${kugouName(concept)} · 推荐歌单" to recommended)
        }
        return sections.filter { it.second.isNotEmpty() }
    }

    fun kugouHubTracks(extraId: String, concept: Boolean = false): List<NeteaseTrack> = runCatching {
        when {
            extraId == "hub:daily" -> {
                val fields = ensureKugouDfid(
                    cookieFields(if (concept) kugouConceptCookie else kugouCookie), concept
                )
                if (fields["token"].orEmpty().isBlank()) return@runCatching emptyList()
                val extra = linkedMapOf(
                    "platform" to "ios",
                    "userid" to (fields["userid"]?.takeIf { it.isNotBlank() } ?: "0"),
                    "token" to fields["token"].orEmpty()
                )
                val root = kugouSignedPost(
                    "https://gateway.kugou.com/everyday_song_recommend",
                    extra, fields, body = "",
                    extraHeaders = mapOf("x-router" to "everydayrec.service.kugou.com"),
                    concept = concept,
                    clientverOverride = if (concept) null else KUGOU_ANDROID_CLIENTVER,
                    saltOverride = if (concept) null else KUGOU_ANDROID_SALT,
                    uaOverride = if (concept) null else KUGOU_ANDROID_UA
                )
                val data = root.optJSONObject("data") ?: root
                val rows = data.optJSONArray("song_list") ?: data.optJSONArray("songs")
                    ?: data.optJSONArray("list") ?: return@runCatching emptyList()
                val songs = mutableListOf<NeteaseTrack>()
                for (i in 0 until rows.length()) {
                    val o = rows.optJSONObject(i) ?: continue
                    val audioInfo = o.optJSONObject("audio_info")
                    val hash = o.optString("hash").ifBlank { audioInfo?.optString("hash").orEmpty() }
                    if (hash.isBlank()) continue
                    val fullName = o.optString("name").ifBlank { o.optString("filename") }
                    val name = o.optString("songname")
                        .ifBlank { audioInfo?.optString("songname").orEmpty() }
                        .ifBlank {
                            if (" - " in fullName) fullName.substringAfter(" - ").trim() else fullName.trim()
                        }
                    if (name.isBlank()) continue
                    val singerArr = o.optJSONArray("singerinfo")
                    val artists = if (singerArr != null && singerArr.length() > 0) {
                        (0 until singerArr.length()).mapNotNull {
                            singerArr.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() }
                        }.joinToString(" / ")
                    } else {
                        o.optString("author_name").ifBlank { o.optString("singername") }
                            .ifBlank { audioInfo?.optString("singername").orEmpty() }
                            .ifBlank {
                                if (" - " in fullName) fullName.substringBefore(" - ").trim() else ""
                            }
                    }
                    val albumInfo = o.optJSONObject("albuminfo") ?: o.optJSONObject("album_info")
                    val albumId = o.optString("album_id")
                        .ifBlank { audioInfo?.optString("album_id").orEmpty() }
                        .ifBlank { albumInfo?.optString("id").orEmpty() }
                    val rawDuration = o.optLong("time_length").takeIf { it > 0 }
                        ?: o.optLong("timelength").takeIf { it > 0 }
                        ?: o.optString("timelen").toLongOrNull()?.takeIf { it > 0 }
                        ?: o.optLong("duration").takeIf { it > 0 }
                        ?: audioInfo?.optLong("timelength")?.takeIf { it > 0 }
                        ?: audioInfo?.optLong("duration")?.takeIf { it > 0 }
                        ?: 0L
                    songs.add(
                        NeteaseTrack(
                            id = o.optLong("audio_id").takeIf { it > 0 }
                                ?: audioInfo?.optLong("audio_id")?.takeIf { it > 0 }
                                ?: hash.hashCode().toLong(),
                            name = name,
                            artists = artists.ifBlank { "未知歌手" },
                            album = o.optString("album_name")
                                .ifBlank { audioInfo?.optString("album_name").orEmpty() }
                                .ifBlank { albumInfo?.optString("name").orEmpty() },
                            coverUrl = o.optString("sizable_cover")
                                .ifBlank { o.optString("image") }
                                .ifBlank { o.optString("cover") }
                                .ifBlank { audioInfo?.optString("image").orEmpty() }
                                .ifBlank { o.optString("album_sizable_cover") }
                                .ifBlank { albumInfo?.optString("sizable_cover").orEmpty() }
                                .ifBlank { o.optJSONObject("trans_param")?.optString("union_cover").orEmpty() }
                                .replace("{size}", "400").replace("http://", "https://"),
                            durationMs = if (rawDuration in 1..9999) rawDuration * 1000 else rawDuration,
                            source = kugouSource(concept),
                            extraId = hash + "|" + albumId
                        )
                    )
                }
                songs.distinctBy { it.extraId }
            }
            extraId.startsWith("hub:cloud:") -> {
                val gcid = extraId.removePrefix("hub:cloud:")
                val fields = ensureKugouDfid(
                    cookieFields(if (concept) kugouConceptCookie else kugouCookie), concept
                )
                if (gcid.isBlank() || fields["token"].orEmpty().isBlank()) return@runCatching emptyList()
                val songs = mutableListOf<NeteaseTrack>()
                for (page in 0 until 50) {
                    val rows = runCatching {
                        val root = kugouSignedGet(
                            "https://gateway.kugou.com/pubsongs/v2/get_other_list_file_nofilt",
                            linkedMapOf(
                                "global_collection_id" to gcid,
                                "begin_idx" to (page * 100).toString(),
                                "pagesize" to "100", "area_code" to "1", "plat" to "1",
                                "type" to "1", "mode" to "1", "personal_switch" to "1",
                                "extend_fields" to "abtags,hot_cmt,popularization",
                                "userid" to fields["userid"].orEmpty(),
                                "token" to fields["token"].orEmpty()
                            ), fields, uuidDash = true, concept = concept,
                            clientverOverride = if (concept) null else KUGOU_ANDROID_CLIENTVER,
                            saltOverride = if (concept) null else KUGOU_ANDROID_SALT,
                            uaOverride = if (concept) null else KUGOU_ANDROID_UA
                        )
                        val data = root.optJSONObject("data") ?: root
                        data.optJSONArray("songs") ?: data.optJSONArray("info") ?: data.optJSONArray("list")
                    }.getOrNull() ?: break
                    if (rows.length() == 0) break
                    for (i in 0 until rows.length()) {
                        val o = rows.optJSONObject(i) ?: continue
                        val hash = o.optString("hash"); if (hash.isBlank()) continue
                        val fullName = o.optString("name").ifBlank { o.optString("filename") }
                        val name = o.optString("songname").ifBlank {
                            if (" - " in fullName) fullName.substringAfter(" - ").trim() else fullName.trim()
                        }
                        if (name.isBlank()) continue
                        val singerArr = o.optJSONArray("singerinfo")
                        val artists = if (singerArr != null && singerArr.length() > 0) {
                            (0 until singerArr.length()).mapNotNull {
                                singerArr.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() }
                            }.joinToString(" / ")
                        } else {
                            o.optString("singername").ifBlank {
                                if (" - " in fullName) fullName.substringBefore(" - ").trim() else ""
                            }
                        }
                        val albumInfo = o.optJSONObject("albuminfo")
                        val timelen = o.optString("timelen").toLongOrNull()?.takeIf { it > 0 }
                        songs.add(
                            NeteaseTrack(
                                id = o.optLong("audio_id"), name = name,
                                artists = artists.ifBlank { "未知歌手" },
                                album = albumInfo?.optString("name").orEmpty()
                                    .ifBlank { o.optString("album_name") },
                                coverUrl = o.optString("cover")
                                    .ifBlank { o.optJSONObject("trans_param")?.optString("union_cover").orEmpty() }
                                    .replace("{size}", "400").replace("http://", "https://"),
                                durationMs = timelen ?: (o.optLong("duration") * 1000),
                                source = kugouSource(concept),
                                extraId = hash + "|" + (albumInfo?.optString("id").orEmpty())
                            )
                        )
                    }
                    if (rows.length() < 100) break
                }
                songs.distinctBy { it.extraId }
            }
            extraId.startsWith("hub:rank:") -> {
                val rankId = extraId.substringAfterLast(":")
                if (rankId.isBlank()) return@runCatching emptyList()
                val urls = listOf(
                    "http://mobilecdn.kugou.com/api/v3/rank/song?format=json&rankid=$rankId&page=1&pagesize=100&area_code=1&version=9108&with_res_tag=1",
                    "http://mobilecdn.kugou.com/api/v3/rank/song?format=json&rankid=$rankId&page=1&pagesize=100&showtype=1"
                )
                for (url in urls) {
                    val tracks = kugouInfoTracks(url, concept)
                    if (tracks.isNotEmpty()) return@runCatching tracks
                }
                emptyList()
            }
            extraId.startsWith("hub:theme:") -> {
                val themeId = extraId.substringAfterLast(":")
                if (themeId.isBlank()) return@runCatching emptyList()
                val urls = listOf(
                    "http://mobilecdn.kugou.com/api/v3/theme/song?format=json&themeid=$themeId&page=1&pagesize=100",
                    "http://mobilecdn.kugou.com/api/v3/theme/song?format=json&id=$themeId&page=1&pagesize=100"
                )
                for (url in urls) {
                    val tracks = kugouInfoTracks(url, concept)
                    if (tracks.isNotEmpty()) return@runCatching tracks
                }
                emptyList()
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    private fun kuwoHeaders(): Map<String, String> =
        if (kuwoCookie.isNotBlank()) mapOf("Cookie" to kuwoCookie) else emptyMap()

    private fun kuwoPlaylistFrom(o: JSONObject): NeteasePlaylist? {
        val id = o.optString("id").toLongOrNull()?.takeIf { it > 0 }
            ?: o.optString("pid").toLongOrNull()?.takeIf { it > 0 }
            ?: o.optString("playlistid").toLongOrNull()
            ?: o.optLong("id").takeIf { it > 0 }
        val name = o.optString("name").ifBlank { o.optString("title") }
        if (id == null || id <= 0 || name.isBlank()) return null
        return NeteasePlaylist(
            id = id, name = name,
            coverUrl = o.optString("img").ifBlank { o.optString("pic") }
                .ifBlank { o.optString("cover") }.replace("http://", "https://"),
            trackCount = o.optString("total").toIntOrNull()?.takeIf { it > 0 }
                ?: o.optString("songnum").toIntOrNull()?.takeIf { it > 0 }
                ?: o.optString("musiccount").toIntOrNull() ?: o.optInt("total"),
            playCount = o.optString("listencnt").toLongOrNull()?.takeIf { it > 0 }
                ?: o.optString("playcnt").toLongOrNull()?.takeIf { it > 0 }
                ?: o.optString("playcount").toLongOrNull() ?: o.optLong("listencnt"),
            source = "kuwo"
        )
    }

    private fun kuwoPlaylistList(urls: List<String>): List<NeteasePlaylist> {
        for (url in urls) {
            val list = runCatching {
                findObjectArray(JSONObject(get(url, kuwoHeaders())), "data", "list", "playlists")
                    .mapNotNull { kuwoPlaylistFrom(it) }.distinctBy { it.id }
            }.getOrDefault(emptyList())
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    fun kuwoHomeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        runCatching {
            val urls = listOf(
                "https://wapi.kuwo.cn/api/pc/bang/bang/bangMenu?httpsStatus=1&reqId=zymusic",
                "https://www.kuwo.cn/api/www/bang/bang/bangMenu?httpsStatus=1&reqId=zymusic"
            )
            var ranks = emptyList<NeteasePlaylist>()
            for (url in urls) {
                ranks = runCatching {
                    val root = JSONObject(get(url, kuwoHeaders()))
                    val groups = findObjectArray(root, "data", "list")
                    val flat = groups.flatMap { o ->
                        val children = jsonObjects(o.optJSONArray("list"))
                            .ifEmpty { jsonObjects(o.optJSONArray("data")) }
                        if (children.isNotEmpty()) children else listOf(o)
                    }
                    flat.mapNotNull { o ->
                        val bangId = o.optString("sourceid").toLongOrNull()?.takeIf { it > 0 }
                            ?: o.optString("bangid").toLongOrNull()?.takeIf { it > 0 }
                            ?: o.optString("id").toLongOrNull()?.takeIf { it > 0 }
                            ?: o.optLong("id").takeIf { it > 0 }
                        val name = o.optString("name").ifBlank { o.optString("title") }
                        if (bangId == null || name.isBlank()) return@mapNotNull null
                        NeteasePlaylist(
                            id = bangId, name = name,
                            coverUrl = o.optString("pic").ifBlank { o.optString("img") }
                                .ifBlank { o.optString("cover") }.replace("http://", "https://"),
                            trackCount = o.optString("total").toIntOrNull() ?: o.optInt("total"),
                            playCount = o.optString("listencnt").toLongOrNull() ?: 0L,
                            source = "kuwo", extraId = "hub:rank:$bangId"
                        )
                    }.distinctBy { it.extraId }.take(30)
                }.getOrDefault(emptyList())
                if (ranks.isNotEmpty()) break
            }
            if (ranks.isEmpty()) {
                ranks = listOf(93L to "酷我热歌榜", 17L to "酷我新歌榜", 16L to "酷我飙升榜")
                    .map { (bangId, name) ->
                        NeteasePlaylist(
                            id = bangId, name = name, coverUrl = "", trackCount = 0,
                            playCount = 0L, source = "kuwo", extraId = "hub:rank:$bangId"
                        )
                    }
            }
            if (ranks.isNotEmpty()) sections.add("酷我 · 排行榜" to ranks)
        }
        runCatching {
            val tagUrls = listOf(
                "https://wapi.kuwo.cn/api/pc/classify/playlist/getTagList?httpsStatus=1&reqId=zymusic",
                "https://www.kuwo.cn/api/www/classify/playlist/getTagList?httpsStatus=1&reqId=zymusic"
            )
            var tags = emptyList<Pair<Long, String>>()
            for (url in tagUrls) {
                tags = runCatching {
                    val root = JSONObject(get(url, kuwoHeaders()))
                    findObjectArray(root, "data", "list")
                        .flatMap { o ->
                            val children = jsonObjects(o.optJSONArray("data"))
                                .ifEmpty { jsonObjects(o.optJSONArray("list")) }
                            if (children.isNotEmpty()) children else listOf(o)
                        }
                        .mapNotNull { o ->
                            val tagId = o.optString("id").toLongOrNull()?.takeIf { it > 0 }
                                ?: o.optLong("id").takeIf { it > 0 }
                            val name = o.optString("name").ifBlank { o.optString("title") }
                            if (tagId == null || name.isBlank()) null else tagId to name
                        }.distinctBy { it.first }
                }.getOrDefault(emptyList())
                if (tags.isNotEmpty()) break
            }
            var added = 0
            for ((tagId, tagName) in tags.take(5)) {
                val playlists = kuwoPlaylistList(listOf(
                    "https://wapi.kuwo.cn/api/pc/classify/playlist/getTagPlayList?id=$tagId&pn=1&rn=20&httpsStatus=1&reqId=zymusic",
                    "https://www.kuwo.cn/api/www/classify/playlist/getTagPlayList?id=$tagId&pn=1&rn=20&httpsStatus=1&reqId=zymusic"
                ))
                if (playlists.isNotEmpty()) {
                    sections.add("酷我 · $tagName" to playlists)
                    added++
                }
            }
            if (added == 0) {
                val playlists = kuwoPlaylistList(listOf(
                    "https://wapi.kuwo.cn/api/pc/classify/playlist/getRcmPlayList?loginUid=0&loginSid=0&appUid=76039576&pn=1&rn=30&order=new"
                ))
                if (playlists.isNotEmpty()) sections.add("酷我 · 歌单分类" to playlists)
            }
        }
        runCatching {
            val recommended = kuwoRecommended()
            if (recommended.isNotEmpty()) sections.add("酷我 · 推荐歌单" to recommended)
        }
        return sections.filter { it.second.isNotEmpty() }
    }

    fun kuwoHubTracks(extraId: String): List<NeteaseTrack> = runCatching {
        if (!extraId.startsWith("hub:rank:")) return@runCatching emptyList()
        val bangId = extraId.substringAfterLast(":")
        if (bangId.isBlank()) return@runCatching emptyList()
        val urls = listOf(
            "https://wapi.kuwo.cn/api/pc/bang/bang/musicList?bangId=$bangId&pn=1&rn=100&httpsStatus=1&reqId=zymusic",
            "https://www.kuwo.cn/api/www/bang/bang/musicList?bangId=$bangId&pn=1&rn=100&httpsStatus=1&reqId=zymusic"
        )
        for (url in urls) {
            val tracks = runCatching {
                val root = JSONObject(get(url, kuwoHeaders()))
                findObjectArray(root, "musicList", "musiclist", "list", "data")
                    .mapNotNull { o ->
                        val rid = o.optString("rid").ifBlank { o.optString("id") }
                            .ifBlank { o.optString("musicrid").substringAfter("_") }
                        val name = o.optString("name").ifBlank { o.optString("title") }
                        if (rid.isBlank() || rid == "0" || name.isBlank()) return@mapNotNull null
                        val duration = o.optString("duration").toLongOrNull()
                            ?: o.optLong("duration")
                        NeteaseTrack(
                            id = rid.toLongOrNull() ?: 0L, name = name,
                            artists = o.optString("artist").ifBlank { "未知歌手" },
                            album = o.optString("album"),
                            coverUrl = o.optString("pic").ifBlank { o.optString("albumpic") }
                                .replace("http://", "https://"),
                            durationMs = if (duration in 1..9999) duration * 1000 else duration,
                            source = "kuwo", extraId = rid
                        )
                    }.distinctBy { it.extraId }
            }.getOrDefault(emptyList())
            if (tracks.isNotEmpty()) return@runCatching tracks
        }
        bangId.toLongOrNull()?.let { kuwoPlaylistTracks(it) } ?: emptyList()
    }.getOrDefault(emptyList())

    private fun sodaHeaders(): Map<String, String> {
        val headers = mutableMapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36",
            "Referer" to "https://www.qishui.com/"
        )
        if (sodaCookie.isNotBlank()) headers["Cookie"] = sodaCookie
        return headers
    }

    private fun sodaCoverUrl(o: JSONObject): String =
        o.optJSONObject("url_cover")?.let { cover ->
            val urls = cover.optJSONArray("urls")
            val uri = cover.optString("uri")
            if (urls != null && urls.length() > 0 && uri.isNotBlank()) urls.optString(0) + uri else ""
        }.orEmpty()
            .ifBlank { o.optJSONObject("cover")?.optString("url").orEmpty() }
            .ifBlank { o.optString("cover_url") }
            .ifBlank { o.optJSONObject("image")?.optString("url").orEmpty() }
            .ifBlank { o.optString("image_url") }
            .ifBlank { o.optString("pic_url") }
            .ifBlank { o.optString("pic") }
            .replace("http://", "https://")

    private fun sodaPlaylistFrom(o: JSONObject): NeteasePlaylist? {
        val playlist = o.optJSONObject("playlist") ?: o
        val playlistId = playlist.optString("id").ifBlank { playlist.optString("playlist_id") }
            .ifBlank { o.optString("playlist_id") }.ifBlank { o.optString("id") }
        val name = playlist.optString("name").ifBlank { playlist.optString("title") }
            .ifBlank { o.optString("name") }.ifBlank { o.optString("title") }
        if (playlistId.isBlank() || name.isBlank()) return null
        return NeteasePlaylist(
            id = playlistId.toLongOrNull() ?: playlistId.hashCode().toLong(),
            name = name,
            coverUrl = sodaCoverUrl(playlist).ifBlank { sodaCoverUrl(o) },
            trackCount = playlist.optInt("track_count").takeIf { it > 0 }
                ?: playlist.optInt("song_count").takeIf { it > 0 }
                ?: playlist.optInt("count"),
            playCount = playlist.optLong("play_count").takeIf { it > 0 }
                ?: playlist.optLong("playcount"),
            source = "soda", extraId = playlistId
        )
    }

    private fun sodaPlaylistList(urls: List<String>): List<NeteasePlaylist> {
        for (url in urls) {
            val list = runCatching {
                val root = JSONObject(get(url, sodaHeaders()))
                findObjectArray(
                    root, "playlists", "playlist_list", "list", "items",
                    "cards", "blocks", "collects", "favorites", "ranks", "charts"
                ).mapNotNull { sodaPlaylistFrom(it) }.distinctBy { it.extraId }
            }.getOrDefault(emptyList())
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    private fun sodaTrackFrom(o: JSONObject): NeteaseTrack? {
        val unwrapped = o.optJSONObject("entity")?.optJSONObject("track_wrapper")?.optJSONObject("track")
            ?: o.optJSONObject("track_wrapper")?.optJSONObject("track")
        val track = unwrapped ?: o.optJSONObject("track") ?: o
        val trackId = track.optString("id").ifBlank { track.optString("track_id") }
            .ifBlank { o.optString("track_id") }.ifBlank { o.optString("item_id") }
        val name = track.optString("name").ifBlank { track.optString("title") }
            .ifBlank { o.optString("name") }.ifBlank { o.optString("title") }
        if (trackId.isBlank() || name.isBlank()) return null
        val artistsArray = track.optJSONArray("artists")
        val artists = if (artistsArray != null && artistsArray.length() > 0) {
            (0 until artistsArray.length()).mapNotNull {
                artistsArray.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() }
            }.joinToString(" / ")
        } else {
            track.optJSONObject("author_info")?.optString("name").orEmpty()
                .ifBlank { o.optJSONObject("author_info")?.optString("name").orEmpty() }
                .ifBlank { track.optString("artist") }
        }
        val album = track.optJSONObject("album")
        val duration = track.optLong("duration").takeIf { it > 0 } ?: o.optLong("duration")
        return NeteaseTrack(
            id = 0, name = name, artists = artists,
            album = album?.optString("name").orEmpty().ifBlank { track.optString("album_name") },
            coverUrl = album?.let { sodaCoverUrl(it) }.orEmpty()
                .ifBlank { sodaCoverUrl(track) }.ifBlank { sodaCoverUrl(o) },
            durationMs = if (duration in 1..9999) duration * 1000 else duration,
            source = "soda", extraId = trackId
        )
    }


    fun sodaUserPlaylists(): List<NeteasePlaylist> {
        if (sodaCookie.isBlank()) return emptyList()
        val mine = sodaPlaylistList(listOf(
            "https://api.qishui.com/luna/pc/me/playlist?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/me/playlists?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/me/playlist?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/user/playlist/list?aid=386088&device_platform=web"
        ))
        val collected = sodaPlaylistList(listOf(
            "https://api.qishui.com/luna/pc/me/collect/playlist?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/me/collect/playlists?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/me/collect/playlist?aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/collect/playlist/list?aid=386088&device_platform=web"
        ))
        val all = (mine + collected).distinctBy { it.extraId }
        if (all.isEmpty()) AppLog.event(AppLog.LOGIN, "soda_user_playlists_empty")
        return all
    }

    fun sodaHomeSections(): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        if (sodaCookie.isNotBlank()) {
            runCatching {
                val mine = sodaPlaylistList(listOf(
                    "https://api.qishui.com/luna/pc/me/playlist?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/pc/me/playlists?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/me/playlist?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/pc/user/playlist/list?aid=386088&device_platform=web"
                ))
                if (mine.isNotEmpty()) sections.add("汽水 · 我的歌单" to mine)
            }
            runCatching {
                val collected = sodaPlaylistList(listOf(
                    "https://api.qishui.com/luna/pc/me/collect/playlist?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/pc/me/collect/playlists?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/me/collect/playlist?aid=386088&device_platform=web",
                    "https://api.qishui.com/luna/pc/collect/playlist/list?aid=386088&device_platform=web"
                ))
                if (collected.isNotEmpty()) sections.add("汽水 · 我的收藏" to collected)
            }
        }
        runCatching {
            val recommended = sodaPlaylistList(listOf(
                "https://api.qishui.com/luna/pc/discover/playlist?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/discover/recommend?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/discover/recommend?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/home/recommend?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/playlist/recommend?aid=386088&device_platform=web"
            ))
            if (recommended.isNotEmpty()) sections.add("汽水 · 发现页推荐歌单" to recommended)
        }
        runCatching {
            val ranks = sodaPlaylistList(listOf(
                "https://api.qishui.com/luna/pc/rank/list?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/discover/rank?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/rank/playlist?aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/chart/list?aid=386088&device_platform=web"
            ))
            if (ranks.isNotEmpty()) sections.add("汽水 · 榜单" to ranks)
        }
        return sections.filter { it.second.isNotEmpty() }
    }

    fun sodaSearchPlaylists(keyword: String): List<NeteasePlaylist> = runCatching {
        if (keyword.isBlank()) return@runCatching emptyList()
        sodaPlaylistList(listOf(
            "https://api.qishui.com/luna/pc/search/playlist?q=${enc(keyword)}&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/search/playlist?keyword=${enc(keyword)}&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/search/playlist?q=${enc(keyword)}&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/search?q=${enc(keyword)}&type=playlist&aid=386088&device_platform=web"
        ))
    }.getOrDefault(emptyList())

    fun sodaPlaylistTracks(extraId: String): List<NeteaseTrack> = runCatching {
        if (extraId.isBlank()) return@runCatching emptyList()
        val playlistId = enc(extraId)
        val urls = listOf(
            "https://api.qishui.com/luna/pc/playlist/detail?playlist_id=$playlistId&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/playlist/detail?playlist_id=$playlistId&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/playlist/track/list?playlist_id=$playlistId&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/h5/playlist?playlist_id=$playlistId&aid=386088&device_platform=web",
            "https://api.qishui.com/luna/pc/playlist/detail?id=$playlistId&aid=386088&device_platform=web"
        )
        for (url in urls) {
            val tracks = runCatching {
                val root = JSONObject(get(url, sodaHeaders()))
                val direct = findObjectArray(
                    root, "media_resources", "tracks", "track_list", "songs", "items", "list"
                )
                    .mapNotNull { sodaTrackFrom(it) }
                if (direct.isNotEmpty()) return@runCatching direct.distinctBy { it.extraId }
                val playlist = root.optJSONObject("data")?.optJSONObject("playlist")
                    ?: root.optJSONObject("playlist")
                if (playlist != null) {
                    return@runCatching findObjectArray(playlist, "tracks", "track_list", "songs", "items", "list")
                        .mapNotNull { sodaTrackFrom(it) }.distinctBy { it.extraId }
                }
                emptyList()
            }.getOrDefault(emptyList())
            if (tracks.isNotEmpty()) return@runCatching tracks
        }
        emptyList()
    }.getOrDefault(emptyList())


    private fun sodaDetailTracks(urls: List<String>): Pair<JSONObject?, List<NeteaseTrack>> {
        for (url in urls) {
            val result = runCatching {
                val root = JSONObject(get(url, sodaHeaders()))
                val tracks = findObjectArray(
                    root, "media_resources", "tracks", "track_list", "songs", "items", "list"
                ).mapNotNull { sodaTrackFrom(it) }.distinctBy { it.extraId }
                root to tracks
            }.getOrNull() ?: continue
            if (result.second.isNotEmpty()) return result
        }
        return null to emptyList()
    }

    private fun sodaInfoObject(root: JSONObject?, vararg keys: String): JSONObject? {
        if (root == null) return null
        val data = root.optJSONObject("data")
        for (key in keys) {
            data?.optJSONObject(key)?.let { return it }
            root.optJSONObject(key)?.let { return it }
        }
        return data
    }

    fun sodaAlbumDetail(albumId: String): Pair<Netease.SearchAlbum?, List<NeteaseTrack>> {
        if (albumId.isBlank()) return null to emptyList()
        val id = enc(albumId)
        val (root, tracks) = sodaDetailTracks(
            listOf(
                "https://api.qishui.com/luna/pc/album/detail?album_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/album/detail?album_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/album/track/list?album_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/h5/album?album_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/album/detail?id=$id&aid=386088&device_platform=web"
            )
        )
        val obj = sodaInfoObject(root, "album", "album_info")
        val name = obj?.optString("name").orEmpty().ifBlank { obj?.optString("title").orEmpty() }
            .ifBlank { tracks.firstOrNull()?.album.orEmpty() }
        if (name.isBlank()) return null to tracks
        val artists = obj?.optJSONArray("artists")
        val artist = if (artists != null && artists.length() > 0) {
            (0 until artists.length())
                .mapNotNull { artists.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() } }
                .joinToString(" / ")
        } else {
            obj?.optJSONObject("author_info")?.optString("name").orEmpty()
                .ifBlank { obj?.optString("artist").orEmpty() }
                .ifBlank { tracks.firstOrNull()?.artists.orEmpty() }
        }
        val info = Netease.SearchAlbum(
            id = albumId.toLongOrNull() ?: albumId.hashCode().toLong(),
            name = name,
            artist = artist,
            coverUrl = obj?.let { sodaCoverUrl(it) }.orEmpty()
                .ifBlank { tracks.firstOrNull()?.coverUrl.orEmpty() },
            source = "soda",
            extraId = albumId,
            trackCount = tracks.size
        )
        return info to tracks
    }

    fun sodaArtistDetail(artistId: String): Pair<Netease.SearchArtist?, List<NeteaseTrack>> {
        if (artistId.isBlank()) return null to emptyList()
        val id = enc(artistId)
        val (root, tracks) = sodaDetailTracks(
            listOf(
                "https://api.qishui.com/luna/pc/artist/detail?artist_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/artist/detail?artist_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/artist/track/list?artist_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/h5/artist?artist_id=$id&aid=386088&device_platform=web",
                "https://api.qishui.com/luna/pc/artist/detail?id=$id&aid=386088&device_platform=web"
            )
        )
        val obj = sodaInfoObject(root, "artist", "artist_info", "author_info")
        val name = obj?.optString("name").orEmpty().ifBlank { obj?.optString("title").orEmpty() }
            .ifBlank { tracks.firstOrNull()?.artists?.substringBefore(" / ").orEmpty() }
        if (name.isBlank()) return null to tracks
        val info = Netease.SearchArtist(
            id = artistId.toLongOrNull() ?: artistId.hashCode().toLong(),
            name = name,
            avatarUrl = obj?.let { sodaCoverUrl(it) }.orEmpty()
                .ifBlank { tracks.firstOrNull()?.coverUrl.orEmpty() },
            albumCount = obj?.optInt("album_count") ?: 0,
            musicCount = obj?.optInt("track_count")?.takeIf { it > 0 } ?: tracks.size,
            source = "soda",
            extraId = artistId
        )
        return info to tracks
    }

    fun kugouSongFromSharePage(url: String, concept: Boolean = false): NeteaseTrack? = runCatching {
        val html = get(url)
        fun field(name: String): String =
            Regex(""""$name"\s*:\s*"([^"]*)"""").find(html)?.groupValues?.get(1).orEmpty()
                .replace("\\/", "/")
        val hash = field("hash").ifBlank {
            Regex("""hash=([0-9A-Fa-f]{32})""").find(url)?.groupValues?.get(1).orEmpty()
        }
        val name = field("songName").ifBlank { field("song_name") }
            .ifBlank { Regex("""<title>([^<]+)</title>""").find(html)?.groupValues?.get(1)
                ?.substringBefore("-")?.trim().orEmpty() }
        if (hash.isBlank() || name.isBlank()) return@runCatching null
        val albumId = field("album_id").ifBlank {
            Regex("""album_id=(\d+)""").find(url)?.groupValues?.get(1).orEmpty()
        }
        NeteaseTrack(
            id = field("audio_id").toLongOrNull() ?: field("album_audio_id").toLongOrNull() ?: 0L,
            name = name,
            artists = field("singerName").ifBlank { field("author_name") },
            album = field("album_name"),
            coverUrl = field("imgUrl").ifBlank { field("img") }
                .replace("{size}", "400").replace("http://", "https://"),
            durationMs = (field("timeLength").toLongOrNull() ?: 0L) * 1000,
            source = kugouSource(concept), extraId = "$hash|$albumId"
        )
    }.getOrNull()

    fun kugouGcidSpecialId(gcid: String): Long? = runCatching {
        val html = get("https://m.kugou.com/songlist/$gcid/")
        Regex(""""specialid"\s*:\s*(\d+)""").find(html)?.groupValues?.get(1)?.toLongOrNull()
    }.getOrNull()

    fun kuwoSongDetail(rid: String): NeteaseTrack? = runCatching {
        val body = get("https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=$rid&httpsStatus=1")
        val info = JSONObject(body.substring(body.indexOf('{')))
            .optJSONObject("data")?.optJSONObject("songinfo") ?: return@runCatching null
        val name = info.optString("songName").ifBlank { info.optString("name") }
        if (name.isBlank()) return@runCatching null
        NeteaseTrack(
            id = rid.toLongOrNull() ?: 0L, name = name,
            artists = info.optString("artist"), album = info.optString("album"),
            coverUrl = info.optString("pic").replace("http://", "https://"),
            durationMs = (info.optString("duration").toLongOrNull() ?: info.optLong("duration")) * 1000,
            source = "kuwo", extraId = rid
        )
    }.getOrNull()

    fun sodaSongDetail(trackId: String): NeteaseTrack? = runCatching {
        val root = JSONObject(get(
            "https://api.qishui.com/luna/track?track_id=${enc(trackId)}&aid=386088&media_type=track",
            sodaHeaders()
        ))
        val track = root.optJSONObject("track") ?: root.optJSONObject("data")?.optJSONObject("track")
            ?: return@runCatching null
        sodaTrackFrom(track) ?: sodaTrackFrom(root)
    }.getOrNull()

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
