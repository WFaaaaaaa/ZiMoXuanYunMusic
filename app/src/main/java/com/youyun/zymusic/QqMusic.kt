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

data class QqProfile(val nickname: String, val avatarUrl: String, val vip: Boolean, val uin: String)

data class QqPlayResult(val url: String?, val error: String = "", val qualityLabel: String = "QQ音乐", val trialUrl: String? = null)

sealed class QqQrState {
    object Waiting : QqQrState()
    object Scanned : QqQrState()
    object Expired : QqQrState()
    data class Success(val session: QqSession) : QqQrState()
    data class Failed(val message: String) : QqQrState()
}

class QqQrTicket(
    val image: Bitmap,
    internal val cookies: MutableMap<String, String>,
    val mode: String = "qq",
    internal val wxUuid: String = "",
    internal var wxLast: Int = 0
)

object QqMusic {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private const val APP_ID = "100497308"
    private const val REDIRECT = "https://y.qq.com/portal/wx_redirect.html?login_type=1&surl=https://y.qq.com/"
    private const val WX_APP_ID = "wx48db31d50e334801"
    private const val WX_REDIRECT = "https://y.qq.com/wkframe/client/login_success.html"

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
        followRedirects: Boolean = true,
        connectTimeoutMs: Int = 15000,
        readTimeoutMs: Int = 20000
    ): Resp {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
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

    fun createWxQr(): QqQrTicket {
        val state = UUID.randomUUID().toString().replace("-", "")
        val url = "https://open.weixin.qq.com/connect/qrconnect?appid=$WX_APP_ID" +
            "&redirect_uri=${enc(WX_REDIRECT)}&response_type=code&scope=snsapi_login&state=$state#wechat_redirect"
        val resp = request(url, headers = mapOf("Referer" to "https://y.qq.com/"))
        if (resp.code !in 200..299) throw IllegalStateException("微信二维码创建失败（HTTP ${resp.code}）")
        val uuid = Regex("connect/qrcode/([A-Za-z0-9]+)").find(resp.body)?.groupValues?.get(1)
            ?: Regex("uuid[\"'=:\\s]+([A-Za-z0-9]{10,})").find(resp.body)?.groupValues?.get(1)
            ?: throw IllegalStateException("微信二维码缺少 uuid，请重试")
        val imgResp = request(
            "https://open.weixin.qq.com/connect/qrcode/$uuid",
            headers = mapOf("Referer" to "https://open.weixin.qq.com/")
        )
        if (imgResp.code !in 200..299 || imgResp.bytes.isEmpty()) {
            throw IllegalStateException("微信二维码图片获取失败（HTTP ${imgResp.code}）")
        }
        val bitmap = BitmapFactory.decodeByteArray(imgResp.bytes, 0, imgResp.bytes.size)
            ?: throw IllegalStateException("微信二维码图片解析失败")
        return QqQrTicket(bitmap, mutableMapOf(), mode = "wx", wxUuid = uuid)
    }

    private fun checkWxQr(ticket: QqQrTicket): QqQrState {
        val lastParam = if (ticket.wxLast == 404) "&last=404" else ""
        val resp = runCatching {
            request(
                "https://lp.open.weixin.qq.com/connect/l/qrconnect?uuid=${ticket.wxUuid}$lastParam&_=${System.currentTimeMillis()}",
                headers = mapOf("Referer" to "https://open.weixin.qq.com/"),
                connectTimeoutMs = 8000, readTimeoutMs = 25000
            )
        }.getOrElse {
            // 长轮询超时按等待处理，下一轮继续
            if (it is java.net.SocketTimeoutException) return QqQrState.Waiting
            return QqQrState.Failed("微信登录轮询失败：${it.message}")
        }
        val errcode = Regex("wx_errcode\\s*=\\s*(\\d+)").find(resp.body)?.groupValues?.get(1)?.toIntOrNull()
            ?: return QqQrState.Failed("微信登录状态返回格式异常")
        val wxCode = Regex("wx_code\\s*=\\s*'([^']*)'").find(resp.body)?.groupValues?.get(1).orEmpty()
        if (errcode !in listOf(408, 404)) {
            AppLog.event(AppLog.LOGIN, "qr_poll", "platform" to "qq_wx",
                "http" to resp.code, "code" to errcode)
        }
        return when (errcode) {
            408 -> QqQrState.Waiting
            404 -> { ticket.wxLast = 404; QqQrState.Scanned }
            402 -> QqQrState.Expired
            403 -> QqQrState.Failed("已取消微信登录")
            405 -> {
                if (wxCode.isBlank()) QqQrState.Failed("微信授权完成，但未返回 code，请刷新二维码重试")
                else runCatching { QqQrState.Success(completeWxLogin(wxCode)) }
                    .getOrElse { QqQrState.Failed(it.message ?: "微信授权交换失败，请刷新二维码重试") }
            }
            else -> QqQrState.Failed("微信登录失败（$errcode）")
        }
    }

    private fun completeWxLogin(wxCode: String): QqSession {
        val payload = JSONObject()
            .put("comm", JSONObject().put("tmeLoginType", 1).put("tmeAppID", "qqmusic")
                .put("platform", "yqq").put("ct", 24).put("cv", 0))
            .put(
                "req", JSONObject()
                    .put("module", "music.login.LoginServer")
                    .put("method", "Login")
                    .put("param", JSONObject().put("code", wxCode).put("strAppid", WX_APP_ID))
            )
            .toString()
        val cookies = mutableMapOf<String, String>()
        var lastError = "微信登录换票失败"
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
                        "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
                        "Accept" to "application/json, text/plain, */*"
                    )
                )
            }.getOrElse { lastError = it.message ?: lastError; continue }
            mergeCookies(cookies, resp.setCookies)
            val root = runCatching { JSONObject(resp.body) }.getOrNull()
            if (root == null) { lastError = "微信登录接口返回格式异常"; continue }
            val req = root.optJSONObject("req")
            if (root.optInt("code") != 0 || (req?.optInt("code") ?: 0) != 0) {
                lastError = req?.optString("message")?.ifBlank { null }
                    ?: req?.optString("msg")?.ifBlank { null }
                    ?: "微信登录接口拒绝了这次授权（code=${req?.optInt("code")}）"
                continue
            }
            val data = req?.optJSONObject("data") ?: JSONObject()
            absorbLoginData(cookies, data)
            val musicKey = cookies["qqmusic_key"].orEmpty()
            if (musicKey.isBlank()) { lastError = "微信登录成功但没拿到 qqmusic_key，会员播放不可用"; continue }
            val musicUin = cookies["qqmusic_uin"].orEmpty()
            if (musicUin.isBlank() || musicUin == "0") { lastError = "微信登录成功但没拿到账号 ID"; continue }
            cookies["login_type"] = "2"
            cookies["tmeLoginType"] = "1"
            cookies["wxuin"] = musicUin
            return QqSession(
                cookie = cookieHeader(cookies),
                uin = musicUin,
                nickname = cookies["nickname"].orEmpty().ifBlank { "QQ 音乐用户" },
                avatarUrl = cookies["qqmusic_avatar"].orEmpty()
            )
        }
        throw IllegalStateException(lastError)
    }

    fun checkQr(ticket: QqQrTicket): QqQrState {
        if (ticket.mode == "wx") return checkWxQr(ticket)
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
        if (values.size < 5) {
            AppLog.event(AppLog.LOGIN, "qr_poll", "platform" to "qq",
                "http" to resp.code, "code" to "format_error")
            return QqQrState.Failed("QQ 登录状态返回格式异常")
        }
        if (values[0] !in listOf("66", "67")) {
            AppLog.event(AppLog.LOGIN, "qr_poll", "platform" to "qq",
                "http" to resp.code, "code" to values[0], "message" to values[4])
        }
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
        fun flatten(obj: JSONObject) {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val raw = obj.opt(key)
                if (raw is JSONObject) {
                    flatten(raw)
                } else {
                    val value = raw?.toString()?.trim().orEmpty()
                    if (value.isNotBlank() && value != "null" && !value.startsWith("[") && cookies[key].isNullOrBlank()) {
                        cookies[key] = value
                    }
                }
            }
        }
        flatten(data)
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

    private val safeCookieKeys = setOf(
        "uin", "qqmusic_uin", "qqmusic_key", "qm_keyst", "musickey", "music_key", "musicid",
        "p_skey", "skey", "ptcz", "RK", "login_type", "tmeLoginType", "wxuin",
        "encryptUin", "euin", "encrypt_uin", "qqmusic_fromtag", "superkey", "supertoken"
    )

    fun safeCookie(cookie: String?): String {
        if (cookie.isNullOrBlank()) return ""
        return parseCookie(cookie).entries
            .filter { (name, value) -> name in safeCookieKeys && value.isNotBlank() }
            .joinToString("; ") { (name, value) -> "$name=${enc(value)}" }
    }

    fun normalizedUin(cookie: String?): String {
        val values = parseCookie(cookie.orEmpty())
        return listOf("musicid", "uin", "qqmusic_uin", "wxuin", "userid")
            .firstNotNullOfOrNull { key ->
                values[key]?.trim()?.removePrefix("o")
                    ?.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() } }
                    ?.trimStart('0')?.takeIf { it.isNotEmpty() }
            } ?: "0"
    }

    private fun musicKey(cookie: String?): String {
        val values = parseCookie(cookie.orEmpty())
        return listOf("qm_keyst", "qqmusic_key", "music_key", "musickey", "strMusicKey")
            .firstNotNullOfOrNull { key -> values[key]?.takeIf { it.isNotBlank() } }.orEmpty()
    }

    private fun authComm(cookie: String?): JSONObject {
        val comm = JSONObject().put("ct", 24).put("cv", 0).put("format", "json")
            .put("uin", normalizedUin(cookie))
        val key = musicKey(cookie)
        if (key.isNotBlank()) comm.put("authst", key)
        return comm
    }

    private fun musicu(
        cookie: String?, module: String, method: String, param: JSONObject, ct: Int = 24
    ): JSONObject {
        val payload = JSONObject()
            .put("comm", JSONObject().put("ct", ct).put("cv", 0).put("platform", "yqq"))
            .put("req", JSONObject().put("module", module).put("method", method).put("param", param))
            .toString()
        val headers = mutableMapOf(
            "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
            "Accept" to "application/json, text/plain, */*"
        )
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = request(
            "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
            contentType = "application/x-www-form-urlencoded", headers = headers
        )
        return runCatching { JSONObject(resp.body) }.getOrDefault(JSONObject())
    }

    private fun musicuAuth(cookie: String?, module: String, method: String, param: JSONObject): JSONObject {
        val payload = JSONObject()
            .put("comm", authComm(cookie))
            .put("req", JSONObject().put("module", module).put("method", method).put("param", param))
            .toString()
        val headers = mutableMapOf(
            "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
            "Accept" to "application/json, text/plain, */*"
        )
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = request(
            "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
            contentType = "application/x-www-form-urlencoded", headers = headers
        )
        return runCatching { JSONObject(resp.body) }.getOrDefault(JSONObject())
    }

    private fun musicuWeb(cookie: String?, module: String, method: String, param: JSONObject): JSONObject {
        val key = musicKey(cookie)
        val gtk = gtk(key)
        val comm = JSONObject()
            .put("cv", 4747474).put("ct", 24).put("format", "json")
            .put("inCharset", "utf-8").put("outCharset", "utf-8")
            .put("notice", 0).put("platform", "yqq.json").put("needNewCode", 1)
            .put("uin", normalizedUin(cookie))
            .put("g_tk_new_20200303", gtk).put("g_tk", gtk)
        val values = parseCookie(cookie.orEmpty())
        val euin = values["euin"]?.takeIf { it.isNotBlank() }
            ?: values["encryptUin"]?.takeIf { it.isNotBlank() }
            ?: values["encrypt_uin"]?.takeIf { it.isNotBlank() }
        if (euin != null) comm.put("euin", euin)
        val payload = JSONObject().put("comm", comm)
            .put("req", JSONObject().put("module", module).put("method", method).put("param", param))
            .toString()
        val headers = mutableMapOf(
            "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
            "Accept" to "application/json, text/plain, */*"
        )
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = request(
            "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
            contentType = "application/json", headers = headers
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

    fun fetchPlaylistCover(dissId: Long, cookie: String?): String {
        val url = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?type=1&json=1&utf8=1" +
            "&onlysong=0&new_format=1&disstid=$dissId&format=json&inCharset=utf8&outCharset=utf-8" +
            "&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = runCatching { request(url, headers = headers) }.getOrNull() ?: return ""
        val root = runCatching { JSONObject(resp.body) }.getOrNull() ?: return ""
        val cd = root.optJSONArray("cdlist")?.optJSONObject(0) ?: return ""
        return cd.optString("logo").ifBlank { cd.optString("diss_cover") }
            .replace("http://", "https://")
    }

    fun fetchPlaylistTracks(dissId: Long, cookie: String?): List<NeteaseTrack> {
        val url = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?type=1&json=1&utf8=1" +
            "&onlysong=0&new_format=1&disstid=$dissId&format=json&inCharset=utf8&outCharset=utf-8" +
            "&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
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

    fun fetchSongDetail(songMid: String): NeteaseTrack? {
        if (songMid.isBlank()) return null
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_play_single_song.fcg?songmid=$songMid" +
            "&tpl=yqq_song_detail&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }.getOrNull()
            ?: return null
        val item = runCatching { JSONObject(resp.body) }.getOrNull()
            ?.optJSONArray("data")?.optJSONObject(0) ?: return null
        return parseQqTrack(item).takeIf { it.qqMid.isNotBlank() && it.name.isNotBlank() }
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

    fun similarSongs(songMid: String, cookie: String?, limit: Int = 6): List<NeteaseTrack> {
        if (songMid.isBlank()) return emptyList()
        val root = runCatching {
            musicu(
                cookie, "music.recommend.TrackRelationServer", "GetSimilarSongs",
                JSONObject().put("songmid", songMid).put("song_mid", songMid)
            )
        }.getOrNull() ?: return emptyList()
        val data = root.optJSONObject("req")?.optJSONObject("data") ?: return emptyList()
        val arr = data.optJSONArray("vec_song") ?: data.optJSONArray("songlist")
            ?: data.optJSONArray("list") ?: data.optJSONArray("songs") ?: return emptyList()
        return (0 until minOf(arr.length(), limit)).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            parseQqTrack(item.optJSONObject("song") ?: item)
        }.filter { it.qqMid.isNotBlank() && it.name.isNotBlank() }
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

    fun searchAlbums(keyword: String, cookie: String?): List<Netease.SearchAlbum> {
        val root = runCatching {
            musicu(cookie, "music.search.SearchCgiService", "DoSearchForQQMusicDesktop",
                JSONObject().put("num_per_page", 24).put("page_num", 1).put("query", keyword).put("search_type", 2))
        }.getOrNull() ?: return emptyList()
        val list = root.optJSONObject("req")?.optJSONObject("data")?.optJSONObject("body")
            ?.optJSONObject("album")?.optJSONArray("list") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONObject(i) ?: return@mapNotNull null
            val mid = item.optString("albumMID").ifBlank { item.optString("mid") }.ifBlank { item.optString("albumMid") }.ifBlank { item.optString("albummid") }
            val name = item.optString("name").ifBlank { item.optString("albumName") }.ifBlank { item.optString("albumname") }
            if (name.isBlank()) return@mapNotNull null
            val singers = item.optJSONArray("singer")
            val artist = item.optString("singerName").ifBlank {
                singers?.optJSONObject(0)?.optString("name").orEmpty()
            }.ifBlank { item.optString("singername") }
            Netease.SearchAlbum(
                id = item.optLong("id", mid.hashCode().toLong()), name = name, artist = artist,
                coverUrl = item.optString("albumPic").ifBlank { item.optString("pic") }.ifBlank { item.optString("cover") }
                    .ifBlank { coverFromAlbumMid(mid) }.replace("http://", "https://"),
                source = "qq", extraId = mid
            )
        }
    }

    fun searchArtists(keyword: String, cookie: String?): List<Netease.SearchArtist> {
        val root = runCatching {
            musicu(cookie, "music.search.SearchCgiService", "DoSearchForQQMusicDesktop",
                JSONObject().put("num_per_page", 24).put("page_num", 1).put("query", keyword).put("search_type", 1))
        }.getOrNull() ?: return emptyList()
        val list = root.optJSONObject("req")?.optJSONObject("data")?.optJSONObject("body")
            ?.optJSONObject("singer")?.optJSONArray("list") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONObject(i) ?: return@mapNotNull null
            val mid = item.optString("singerMID").ifBlank { item.optString("mid") }.ifBlank { item.optString("singerMid") }.ifBlank { item.optString("singermid") }
            val name = item.optString("name").ifBlank { item.optString("singerName") }.ifBlank { item.optString("singername") }
            if (name.isBlank()) return@mapNotNull null
            Netease.SearchArtist(
                id = item.optLong("id", mid.hashCode().toLong()), name = name,
                avatarUrl = item.optString("singerPic").ifBlank { item.optString("pic") }.ifBlank { item.optString("avatar") }.ifBlank { item.optString("cover") }
                    .ifBlank { if (mid.isBlank()) "" else "https://y.gtimg.cn/music/photo_new/T001R300x300M000$mid.jpg" }
                    .replace("http://", "https://"),
                albumCount = item.optInt("albumNum", item.optInt("albumCount")),
                musicCount = item.optInt("songNum", item.optInt("songCount")),
                source = "qq", extraId = mid
            )
        }
    }

    fun fetchArtistAlbums(singerMid: String, singerName: String): List<Netease.SearchAlbum> {
        if (singerMid.isBlank()) return emptyList()
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_v8_singer_album.fcg?singermid=" + singerMid +
            "&order=time&begin=0&num=60&exstatus=1&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }.getOrNull()
            ?: return emptyList()
        val data = runCatching { JSONObject(resp.body) }.getOrNull()?.optJSONObject("data") ?: return emptyList()
        val list = data.optJSONArray("list") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONObject(i) ?: return@mapNotNull null
            val mid = item.optString("albumMID").ifBlank { item.optString("albumMid") }
                .ifBlank { item.optString("albummid") }.ifBlank { item.optString("mid") }
            val name = item.optString("albumName").ifBlank { item.optString("albumname") }
                .ifBlank { item.optString("name") }
            if (name.isBlank()) return@mapNotNull null
            val pubTime = item.optString("pubTime").ifBlank { item.optString("publishTime") }
                .ifBlank { item.optString("public_time") }
            val publishMs = runCatching {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).parse(pubTime)?.time ?: 0L
            }.getOrDefault(0L)
            Netease.SearchAlbum(
                id = item.optLong("albumID", mid.hashCode().toLong()),
                name = name,
                artist = singerName,
                coverUrl = coverFromAlbumMid(mid),
                source = "qq",
                extraId = mid,
                publishTime = publishMs,
                trackCount = item.optInt("total", item.optInt("songNum", item.optInt("trackCount")))
            )
        }.sortedByDescending { it.publishTime }
    }

    fun fetchArtistDesc(singerMid: String): String {
        if (singerMid.isBlank()) return ""
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_v8_singer_info_cp.fcg?singermid=" + singerMid +
            "&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }.getOrNull()
            ?: return ""
        val data = runCatching { JSONObject(resp.body) }.getOrNull()?.optJSONObject("data") ?: return ""
        val desc = data.optString("SingerDesc").ifBlank { data.optString("desc") }
            .ifBlank { data.optString("singerDesc") }.ifBlank { data.optString("introduction") }
        return desc.replace(Regex("<[^>]+>"), "").trim()
    }

    fun fetchAlbumTracks(albumMid: String, albumName: String, cookie: String?): List<NeteaseTrack> {
        if (albumMid.isNotBlank()) {
            val url = "https://c.y.qq.com/v8/fcg-bin/fcg_v8_album_info_cp.fcg?albummid=$albumMid&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
            val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }.getOrNull()
            val data = resp?.let { runCatching { JSONObject(it.body) }.getOrNull() }?.optJSONObject("data")
            val list = data?.optJSONArray("list")
            if (list != null && list.length() > 0) {
                return (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(::parseQqTrack) }
                    .filter { it.qqMid.isNotBlank() }
            }
        }
        if (albumName.isBlank()) return emptyList()
        return searchSongs(albumName, cookie).filter { it.album.contains(albumName, true) || albumName.contains(it.album, true) }
            .ifEmpty { searchSongs(albumName, cookie) }
    }

    fun fetchAlbumInfo(albumKey: String): Netease.SearchAlbum? {
        if (albumKey.isBlank()) return null
        val param = if (albumKey.all { it.isDigit() }) "albumid=$albumKey" else "albummid=$albumKey"
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_v8_album_info_cp.fcg?$param" +
            "&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }
            .getOrNull() ?: return null
        val data = runCatching { JSONObject(resp.body) }.getOrNull()?.optJSONObject("data")
            ?: return null
        val mid = data.optString("mid").ifBlank { data.optString("albumMID") }
            .ifBlank { data.optString("albummid") }.ifBlank { data.optString("albumMid") }
            .ifBlank { if (albumKey.all { it.isDigit() }) "" else albumKey }
        val name = data.optString("name").ifBlank { data.optString("albumName") }
            .ifBlank { data.optString("albumname") }
        if (name.isBlank()) return null
        val singers = data.optJSONArray("singerlist") ?: data.optJSONArray("singer")
        val artist = data.optString("singername").ifBlank { data.optString("singerName") }
            .ifBlank {
                if (singers == null) "" else (0 until singers.length())
                    .mapNotNull { singers.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() } }
                    .joinToString(" / ")
            }
        return Netease.SearchAlbum(
            id = data.optLong("id").takeIf { it > 0 }
                ?: data.optLong("albumID").takeIf { it > 0 }
                ?: mid.hashCode().toLong(),
            name = name,
            artist = artist,
            coverUrl = coverFromAlbumMid(mid),
            source = "qq",
            extraId = mid,
            trackCount = data.optInt("total").takeIf { it > 0 }
                ?: (data.optJSONArray("list")?.length() ?: 0)
        )
    }

    fun fetchArtistInfo(singerKey: String): Netease.SearchArtist? {
        if (singerKey.isBlank()) return null
        val param = if (singerKey.all { it.isDigit() }) "singerid=$singerKey" else "singermid=$singerKey"
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_v8_singer_info_cp.fcg?$param" +
            "&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val resp = runCatching { request(url, headers = mapOf("Referer" to "https://y.qq.com/")) }
            .getOrNull() ?: return null
        val data = runCatching { JSONObject(resp.body) }.getOrNull()?.optJSONObject("data")
            ?: return null
        val mid = data.optString("SingerMid").ifBlank { data.optString("singerMID") }
            .ifBlank { data.optString("singermid") }.ifBlank { data.optString("mid") }
            .ifBlank { if (singerKey.all { it.isDigit() }) "" else singerKey }
        val name = data.optString("SingerName").ifBlank { data.optString("singerName") }
            .ifBlank { data.optString("singername") }.ifBlank { data.optString("name") }
        if (name.isBlank()) return null
        return Netease.SearchArtist(
            id = data.optLong("SingerId").takeIf { it > 0 }
                ?: data.optLong("singerID").takeIf { it > 0 }
                ?: data.optLong("id").takeIf { it > 0 }
                ?: mid.hashCode().toLong(),
            name = name,
            avatarUrl = if (mid.isBlank()) "" else
                "https://y.gtimg.cn/music/photo_new/T001R300x300M000$mid.jpg",
            albumCount = data.optInt("AlbumNum", data.optInt("albumNum")),
            musicCount = data.optInt("SongNum", data.optInt("songNum")),
            source = "qq",
            extraId = mid
        )
    }

    fun fetchPlaylistInfo(dissId: Long, cookie: String?): NeteasePlaylist? {
        val url = "https://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?type=1&json=1&utf8=1" +
            "&onlysong=0&new_format=1&disstid=$dissId&format=json&inCharset=utf8&outCharset=utf-8" +
            "&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = runCatching { request(url, headers = headers) }.getOrNull() ?: return null
        val cd = runCatching { JSONObject(resp.body) }.getOrNull()
            ?.optJSONArray("cdlist")?.optJSONObject(0) ?: return null
        val name = cd.optString("dissname").ifBlank { cd.optString("name") }
            .ifBlank { cd.optString("title") }
        if (name.isBlank()) return null
        return NeteasePlaylist(
            id = cd.optLong("disstid").takeIf { it > 0 } ?: dissId,
            name = name,
            coverUrl = cd.optString("logo").ifBlank { cd.optString("diss_cover") }
                .replace("http://", "https://"),
            trackCount = cd.optInt("songnum").takeIf { it > 0 }
                ?: (cd.optJSONArray("songlist")?.length() ?: 0),
            playCount = cd.optLong("visitnum"),
            source = "qq"
        )
    }

    fun fetchPersonalizedPlaylistTracks(id: Long, cookie: String?): List<NeteaseTrack> {
        val direct = runCatching { fetchPlaylistTracks(id, cookie) }.getOrDefault(emptyList())
        if (direct.isNotEmpty()) return direct
        val params = listOf(
            JSONObject().put("disstid", id).put("song_begin", 0).put("song_num", 1000)
                .put("userinfo", 0).put("pic_dpi", 300),
            JSONObject().put("id", id).put("song_begin", 0).put("song_num", 1000)
                .put("userinfo", 0).put("pic_dpi", 300),
            JSONObject().put("dirid", id).put("optype", 3).put("tag", 1)
                .put("userinfo", 0).put("pic_dpi", 300)
                .put("song_begin", 0).put("song_num", 1000)
        )
        for (param in params) {
            for (auth in listOf(false, true)) {
                val root = runCatching {
                    if (auth) musicuAuth(cookie, "music.srfDissInfo.aiDissInfo", "uniform_get_Dissinfo", param)
                    else musicuWeb(cookie, "music.srfDissInfo.aiDissInfo", "uniform_get_Dissinfo", param)
                }.getOrNull() ?: continue
                val data = root.optJSONObject("req")?.optJSONObject("data") ?: continue
                val page = data.optJSONArray("cdlist")?.optJSONObject(0) ?: data
                val tracks = parseHubTracks(
                    page.optJSONArray("songlist") ?: page.optJSONArray("songList")
                        ?: data.optJSONArray("songlist")
                )
                if (tracks.isNotEmpty()) return tracks
            }
        }
        return emptyList()
    }

    fun fetchSongUrl(mid: String, mediaMid: String, cookie: String?, preferQuality: String = "qqflac"): QqPlayResult {
        val fetchStartedAt = System.currentTimeMillis()
        if (mid.isBlank()) return QqPlayResult(null, "QQ 音乐缺少歌曲标识")
        val uin = normalizedUin(cookie)
        val key = musicKey(cookie)
        val loggedIn = uin != "0" && key.isNotBlank()
        val values = parseCookie(cookie.orEmpty())
        val loginType = when {
            values["tmeLoginType"] in setOf("1", "2") -> values["tmeLoginType"]
            values["login_type"] in setOf("1", "2") -> values["login_type"]
            key.startsWith("W_X", ignoreCase = true) || !values["wxuin"].isNullOrBlank() -> "1"
            else -> "2"
        }
        val guid = (java.security.SecureRandom().nextLong().ushr(1) % 9000000000L + 1000000000L).toString()
        val fileMid = mediaMid.ifBlank { mid }
        val allCandidates = listOf(
            Triple("AI00$fileMid.flac", "QQ臻品母带", "flac"),
            Triple("RS01$fileMid.flac", "QQ Hi-Res", "flac"),
            Triple("F000$fileMid.flac", "QQ无损", "flac"),
            Triple("M800$fileMid.mp3", "QQ极高", "mp3"),
            Triple("M500$fileMid.mp3", "QQ高品", "mp3"),
            Triple("C400$fileMid.m4a", "QQ标准", "m4a")
        )
        val startIndex = when (preferQuality) {
            "qqmaster" -> 0
            "qqhires" -> 1
            "qq320" -> 3
            "qq128" -> 4
            "qq96" -> 5
            else -> 2
        }
        val candidates = allCandidates.drop(startIndex)
        val comm = JSONObject()
            .put("cv", 0)
            .put("ct", if (loggedIn) 19 else 24)
            .put("format", "json")
            .put("inCharset", "utf-8")
            .put("outCharset", "utf-8")
            .put("notice", 0)
            .put("platform", "yqq.json")
            .put("needNewCode", 1)
            .put("uin", uin)
        if (loggedIn) {
            comm.put("authst", key)
            comm.put("tmeLoginType", loginType)
        }
        val param = JSONObject()
            .put("guid", guid)
            .put("songmid", JSONArray().apply { candidates.forEach { put(mid) } })
            .put("songtype", JSONArray().apply { candidates.forEach { put(0) } })
            .put("filename", JSONArray().apply { candidates.forEach { put(it.first) } })
            .put("uin", uin)
            .put("loginflag", if (loggedIn) 1 else 0)
            .put("platform", "20")
        val payload = JSONObject()
            .put("comm", comm)
            .put(
                "req_0", JSONObject()
                    .put("module", "vkey.GetVkeyServer")
                    .put("method", "CgiGetVkey")
                    .put("param", param)
            )
            .toString()
        val headers = mutableMapOf(
            "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
            "Accept" to "application/json, text/plain, */*"
        )
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        AppLog.event(AppLog.PLAY, "url_fetch_start", "platform" to "qq",
            "songId" to mid, "requestedLevel" to preferQuality, "loggedIn" to loggedIn,
            "candidates" to candidates.joinToString(",") { it.second })
        val resp = runCatching {
            request(
                "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
                contentType = "application/x-www-form-urlencoded", headers = headers
            )
        }.getOrElse { error ->
            AppLog.error(AppLog.PLAY, "url_fetch_failed", error, "platform" to "qq",
                "songId" to mid, "requestedLevel" to preferQuality,
                "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
            return QqPlayResult(null, "QQ 音乐播放地址请求失败：${error.message}")
        }
        val root = runCatching { JSONObject(resp.body) }.getOrNull()
            ?: return QqPlayResult(null, "QQ 音乐播放接口返回格式异常（HTTP ${resp.code}）")
        val req = root.optJSONObject("req_0") ?: root.optJSONObject("req")
        val data = req?.optJSONObject("data")
            ?: return QqPlayResult(null, "QQ 音乐播放接口无数据（code=${root.optInt("code")}/${req?.optInt("code")}）")
        val infos = data.optJSONArray("midurlinfo") ?: JSONArray()
        val sip = data.optJSONArray("sip")?.optString(0).orEmpty()
            .ifBlank { "https://isure.stream.qqmusic.qq.com/" }
            .replace("http://", "https://")
        var firstResult = -1
        var firstTip = ""
        var trialUrl: String? = null
        for (i in 0 until infos.length()) {
            val info = infos.optJSONObject(i) ?: continue
            if (firstResult < 0) {
                firstResult = info.optInt("result", -1)
                firstTip = info.optString("tips")
            }
            val purl = info.optString("purl")
            val candidateTrial = purl.isNotBlank() &&
                (info.optString("tips").contains("试听") || purl.contains("trial", true))
            AppLog.event(AppLog.PLAY, "url_candidate", "platform" to "qq",
                "songId" to mid, "level" to (candidates.getOrNull(i)?.second ?: i.toString()),
                "http" to resp.code, "result" to info.optInt("result", -1),
                "tips" to info.optString("tips"), "trial" to candidateTrial,
                "hasUrl" to purl.isNotBlank(),
                "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
            if (candidateTrial) {
                firstTip = "QQ 音乐当前只能试听，已切换内置音源"
                if (trialUrl == null) trialUrl = if (purl.startsWith("http")) purl else sip + purl
                continue
            }
            if (purl.isNotBlank()) {
                val label = candidates.getOrNull(i)?.second ?: "QQ音乐"
                AppLog.event(AppLog.PLAY, "url_fetch_done", "platform" to "qq",
                    "songId" to mid, "requestedLevel" to preferQuality,
                    "chosenLevel" to label, "trial" to false,
                    "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
                return QqPlayResult(if (purl.startsWith("http")) purl else sip + purl, "", label)
            }
        }
        val reason = when {
            firstTip.isNotBlank() -> firstTip
            !loggedIn -> "未登录或登录凭证不完整，请在设置-音源重新登录 QQ 音乐"
            firstResult == 104003 -> "这首歌需要绿钻会员或受版权限制（result=104003）"
            else -> "QQ 音乐没有返回播放地址（retcode=${data.optInt("retcode")}，result=$firstResult）"
        }
        AppLog.event(AppLog.PLAY, "url_fetch_done", "platform" to "qq",
            "songId" to mid, "requestedLevel" to preferQuality, "chosenLevel" to "none",
            "trial" to (trialUrl != null), "reason" to reason,
            "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
        return QqPlayResult(null, "QQ 音乐无法播放：$reason", trialUrl = trialUrl)
    }

    fun fetchLyrics(mid: String, cookie: String?): List<Netease.LyricLine> {
        if (mid.isBlank()) return emptyList()
        val payload = JSONObject()
            .put("comm", JSONObject().put("ct", 24).put("cv", 4747474).put("platform", "yqq.json"))
            .put(
                "lyric", JSONObject()
                    .put("module", "music.musichallSong.PlayLyricInfo")
                    .put("method", "GetPlayLyricInfo")
                    .put("param", JSONObject().put("songMid", mid).put("trans", 1))
            )
            .toString()
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = runCatching {
            request(
                "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
                contentType = "application/x-www-form-urlencoded", headers = headers
            )
        }.getOrNull() ?: return emptyList()
        val data = runCatching { JSONObject(resp.body) }.getOrNull()
            ?.optJSONObject("lyric")?.optJSONObject("data") ?: return emptyList()
        fun decode(value: String): String {
            if (value.isBlank()) return ""
            if (value.contains("[") && value.contains("]")) return value
            return runCatching {
                String(android.util.Base64.decode(value, android.util.Base64.DEFAULT), Charsets.UTF_8)
            }.getOrDefault("")
        }
        val lines = Netease.parseLrcLines(decode(data.optString("lyric")))
        val translations = Netease.parseLrcLines(decode(data.optString("trans")))
        if (translations.isEmpty()) return lines
        return lines.map { line ->
            val match = translations.minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
            if (match != null && kotlin.math.abs(match.timeMs - line.timeMs) <= 600 && match.text != line.text) {
                line.copy(translation = match.text)
            } else line
        }
    }

    private fun findText(root: Any?, keys: Set<String>): String {
        when (root) {
            is JSONObject -> {
                for (key in keys) {
                    val value = root.opt(key)?.toString()?.trim().orEmpty()
                    if (value.isNotBlank() && value != "null" && !value.startsWith("{") && !value.startsWith("[")) {
                        return value
                    }
                }
                val names = root.keys()
                while (names.hasNext()) {
                    val found = findText(root.opt(names.next()), keys)
                    if (found.isNotBlank()) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until root.length()) {
                    val found = findText(root.opt(i), keys)
                    if (found.isNotBlank()) return found
                }
            }
        }
        return ""
    }

    fun fetchProfile(cookie: String): QqProfile? {
        val uin = normalizedUin(cookie)
        if (uin == "0") return null
        val values = parseCookie(cookie)
        var nickname = listOf("nickname", "nick", "ptnick_$uin", "ptnick_0$uin")
            .firstNotNullOfOrNull { values[it]?.takeIf { v -> v.isNotBlank() } }.orEmpty()
        nickname = runCatching { java.net.URLDecoder.decode(nickname, "UTF-8") }.getOrDefault(nickname)
        var avatar = values["qqmusic_avatar"].orEmpty()
        val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_get_profile_homepage.fcg?cid=205360838" +
            "&userid=$uin&reqfrom=1&g_tk=5381&loginUin=$uin&hostUin=0&format=json" +
            "&inCharset=utf8&outCharset=utf-8&notice=0&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/n/ryqq/profile")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        runCatching { request(url, headers = headers) }.getOrNull()?.let { resp ->
            runCatching { JSONObject(resp.body) }.getOrNull()?.let { root ->
                findText(root, setOf("nick", "nickname", "hostname")).takeIf { it.isNotBlank() }?.let {
                    nickname = runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it)
                }
                findText(root, setOf("headpic", "avatar", "avatarUrl")).takeIf { it.isNotBlank() }?.let {
                    avatar = it.replace("http://", "https://")
                }
            }
        }
        var vip = false
        runCatching {
            musicuAuth(cookie, "VipLogin.VipLoginInter", "vip_login_base", JSONObject())
        }.getOrNull()?.let { root ->
            val identity = root.optJSONObject("req")?.optJSONObject("data")?.optJSONObject("identity")
            if (identity != null) {
                vip = identity.optInt("music_vip_level") > 0 ||
                    identity.optInt("green_vip_level") > 0 ||
                    identity.optInt("luxury_vip_level") > 0 ||
                    identity.optInt("vip_type") > 0 ||
                    identity.optInt("is_vip") > 0
            }
        }
        if (avatar.isBlank()) avatar = "https://q1.qlogo.cn/g?b=qq&nk=$uin&s=640"
        return QqProfile(nickname.ifBlank { "QQ 音乐用户" }, avatar, vip, uin)
    }

    fun fetchUserPlaylists(cookie: String): List<NeteasePlaylist> {
        val uin = normalizedUin(cookie)
        if (uin == "0") return emptyList()
        val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_user_created_diss?hostuin=$uin" +
            "&sin=0&size=100&format=json&inCharset=utf8&outCharset=utf-8"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/portal/profile.html")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = runCatching { request(url, headers = headers) }.getOrNull() ?: return emptyList()
        val root = runCatching { JSONObject(resp.body) }.getOrNull() ?: return emptyList()
        val dissList = root.optJSONObject("data")?.optJSONArray("disslist")
            ?: root.optJSONArray("disslist") ?: return emptyList()
        val list = mutableListOf<NeteasePlaylist>()
        for (i in 0 until dissList.length()) {
            val item = dissList.optJSONObject(i) ?: continue
            val dissId = item.optLong("dissid", item.optLong("tid", item.optLong("id")))
            if (dissId <= 0) continue
            val name = item.optString("dissname").ifBlank { item.optString("name") }
            val dirId = item.optInt("dirid", item.optInt("dirId"))
            list.add(
                NeteasePlaylist(
                    id = dissId,
                    name = name,
                    coverUrl = item.optString("diss_cover").ifBlank { item.optString("cover") }
                        .replace("http://", "https://"),
                    trackCount = item.optInt("song_cnt", item.optInt("songnum")),
                    playCount = item.optLong("listen_num"),
                    source = "qq",
                    liked = dirId == 201 || name.contains("我喜欢") || name.contains("喜欢的音乐")
                )
            )
        }
        return list
    }

    private fun parseHubPlaylist(item: JSONObject): NeteasePlaylist? {
        val dissId = item.optLong(
            "dissid",
            item.optLong("dissId", item.optLong("id", item.optLong("content_id")))
        )
        val name = item.optString("dissname").ifBlank { item.optString("name") }
            .ifBlank { item.optString("title") }
        if (dissId <= 0 || name.isBlank()) return null
        return NeteasePlaylist(
            id = dissId,
            name = name,
            coverUrl = item.optString("imgurl").ifBlank { item.optString("imgUrl") }
                .ifBlank { item.optString("cover") }.ifBlank { item.optString("logo") }
                .replace("http://", "https://"),
            trackCount = item.optInt("songnum", item.optInt("songNum", item.optInt("song_cnt"))),
            playCount = item.optLong(
                "listennum",
                item.optLong("listen_num", item.optLong("listenNum"))
            ),
            source = "qq"
        )
    }

    private fun parseHubTracks(arr: JSONArray?): List<NeteaseTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val song = item.optJSONObject("songInfo") ?: item.optJSONObject("data") ?: item
            val track = parseQqTrack(song)
            if (track.qqMediaMid.isBlank()) {
                track.copy(
                    qqMediaMid = song.optString("strMediaMid")
                        .ifBlank { song.optString("mediaMid") }
                )
            } else track
        }.filter { it.qqMid.isNotBlank() && it.name.isNotBlank() }
    }

    private fun qqGetJson(url: String, cookie: String?): JSONObject {
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = request(url, headers = headers)
        return runCatching { JSONObject(resp.body) }.getOrDefault(JSONObject())
    }

    fun homeSections(cookie: String?): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        fun addSection(title: String, block: () -> List<NeteasePlaylist>) {
            runCatching(block).getOrNull()?.takeIf { it.isNotEmpty() }
                ?.let { sections.add(title to it) }
        }
        addSection("QQ音乐 · 排行榜") {
            val root = musicu(
                cookie, "musicToplist.ToplistInfoServer", "GetAll", JSONObject()
            )
            val data = root.optJSONObject("req")?.optJSONObject("data")
            val list = mutableListOf<NeteasePlaylist>()
            fun addTop(item: JSONObject) {
                val topId = item.optInt(
                    "topId",
                    item.optInt("topid", item.optInt("id"))
                )
                val name = item.optString("title").ifBlank { item.optString("topTitle") }
                    .ifBlank { item.optString("name") }
                if (topId <= 0 || name.isBlank()) return
                list.add(
                    NeteasePlaylist(
                        id = topId.toLong(),
                        name = name,
                        coverUrl = item.optString("picUrl")
                            .ifBlank { item.optString("headPicUrl") }
                            .ifBlank { item.optString("frontPicUrl") }
                            .ifBlank { item.optString("musichallPicUrl") }
                            .ifBlank { item.optString("cover") }
                            .replace("http://", "https://"),
                        trackCount = item.optJSONArray("song")?.length()
                            ?: item.optInt("songNum", item.optInt("songnum")),
                        playCount = item.optLong(
                            "listenNum",
                            item.optLong("listen_num", item.optLong("playCount"))
                        ),
                        source = "qq",
                        extraId = "hub:toplist:$topId"
                    )
                )
            }
            val groups = data?.optJSONArray("group")
            if (groups != null) {
                for (i in 0 until groups.length()) {
                    val group = groups.optJSONObject(i) ?: continue
                    val tops = group.optJSONArray("toplist")
                        ?: group.optJSONArray("topList")
                        ?: group.optJSONArray("list")
                        ?: continue
                    for (j in 0 until tops.length()) {
                        tops.optJSONObject(j)?.let(::addTop)
                    }
                }
            }
            if (list.isEmpty()) {
                val tops = data?.optJSONArray("toplist")
                    ?: data?.optJSONArray("topList")
                    ?: data?.optJSONArray("list")
                if (tops != null) {
                    for (i in 0 until tops.length()) {
                        tops.optJSONObject(i)?.let(::addTop)
                    }
                }
            }
            list.distinctBy { it.extraId }.take(20).ifEmpty {
                listOf(
                    62 to "飙升榜",
                    26 to "热歌榜",
                    27 to "新歌榜",
                    4 to "流行指数榜",
                    58 to "说唱榜",
                    57 to "电音榜",
                    60 to "抖音排行榜",
                    3 to "欧美榜",
                    16 to "韩国榜",
                    17 to "日本榜"
                ).map { (topId, name) ->
                    NeteasePlaylist(
                        id = topId.toLong(),
                        name = name,
                        coverUrl = "",
                        trackCount = 0,
                        playCount = 0,
                        source = "qq",
                        extraId = "hub:toplist:$topId"
                    )
                }
            }
        }
        val wanted = listOf("华语", "流行", "摇滚", "民谣", "电子", "轻音乐", "说唱", "ACG", "欧美", "治愈")
        val categoryIds = runCatching {
            val root = qqGetJson(
                "https://c.y.qq.com/splcloud/fcgi-bin/fcg_get_diss_tag_conf.fcg" +
                    "?format=json&inCharset=utf8&outCharset=utf-8&notice=0" +
                    "&platform=yqq.json&needNewCode=0&g_tk=5381&loginUin=0&hostUin=0",
                cookie
            )
            val map = mutableMapOf<String, Int>()
            val categories = root.optJSONObject("data")?.optJSONArray("categories")
                ?: root.optJSONArray("categories")
            if (categories != null) {
                for (i in 0 until categories.length()) {
                    val group = categories.optJSONObject(i) ?: continue
                    val items = group.optJSONArray("items")
                        ?: group.optJSONArray("categoryList")
                        ?: group.optJSONArray("list")
                        ?: continue
                    for (j in 0 until items.length()) {
                        val item = items.optJSONObject(j) ?: continue
                        val categoryId = item.optInt("categoryId", item.optInt("id"))
                        val name = item.optString("categoryName")
                            .ifBlank { item.optString("name") }
                        if (categoryId > 0 && name.isNotBlank()) map[name] = categoryId
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
        val picked = wanted.mapNotNull { name ->
            categoryIds[name]?.let { name to it }
        }.take(6)
        if (picked.isNotEmpty()) {
            picked.forEach { (name, categoryId) ->
                addSection("QQ音乐 · $name") {
                    val root = qqGetJson(
                        "https://c.y.qq.com/splcloud/fcgi-bin/fcg_get_diss_by_tag.fcg" +
                            "?picmid=1&g_tk=5381&loginUin=0&hostUin=0&format=json" +
                            "&inCharset=utf8&outCharset=utf-8&notice=0&platform=yqq.json" +
                            "&needNewCode=0&categoryId=$categoryId&sortId=5&sin=0&ein=19",
                        cookie
                    )
                    val arr = root.optJSONObject("data")?.optJSONArray("list")
                        ?: root.optJSONArray("list")
                    if (arr == null) emptyList()
                    else (0 until arr.length())
                        .mapNotNull { arr.optJSONObject(it)?.let(::parseHubPlaylist) }
                }
            }
        } else {
            listOf("华语", "流行", "摇滚", "轻音乐").forEach { name ->
                addSection("QQ音乐 · $name") { searchPlaylists(name, cookie).take(12) }
            }
        }
        addSection("QQ音乐 · 推荐歌单") { fetchRecommendedPlaylists(cookie, 20) }
        return sections
    }

    fun hubTracks(extraId: String, cookie: String?): List<NeteaseTrack> = runCatching {
        val trimmed = extraId.trim()
        if (trimmed == "hub:daily") {
            if (cookie.isNullOrBlank() || normalizedUin(cookie) == "0" || musicKey(cookie).isBlank()) {
                return@runCatching emptyList<NeteaseTrack>()
            }
            fun dailyPage(begin: Int): Pair<List<NeteaseTrack>, Int> {
                val param = JSONObject().put("dirid", 202).put("optype", 3)
                    .put("tag", 1).put("userinfo", 0).put("pic_dpi", 300)
                    .put("song_begin", begin).put("song_num", 100)
                var root = runCatching {
                    musicuWeb(cookie, "music.srfDissInfo.aiDissInfo", "uniform_get_Dissinfo", param)
                }.getOrNull()
                var data = root?.optJSONObject("req")?.optJSONObject("data")
                var page = data?.optJSONArray("cdlist")?.optJSONObject(0) ?: data
                if (page?.optJSONArray("songlist") == null) {
                    root = runCatching {
                        musicuAuth(cookie, "music.srfDissInfo.aiDissInfo", "uniform_get_Dissinfo", param)
                    }.getOrNull()
                    data = root?.optJSONObject("req")?.optJSONObject("data")
                    page = data?.optJSONArray("cdlist")?.optJSONObject(0) ?: data
                }
                val total = page?.optInt("total_song_num", 0)?.takeIf { it > 0 }
                    ?: page?.optInt("songnum", 0) ?: 0
                return parseHubTracks(page?.optJSONArray("songlist")) to total
            }
            val (first, total) = dailyPage(0)
            if (first.isEmpty()) return@runCatching emptyList<NeteaseTrack>()
            val out = first.toMutableList()
            var begin = first.size
            while (out.size < 30 && (total <= 0 || begin < total) && begin > 0) {
                val (page, _) = dailyPage(begin)
                if (page.isEmpty()) break
                val before = out.size
                page.forEach { track ->
                    if (out.none { it.qqMid == track.qqMid }) out.add(track)
                }
                if (out.size == before) break
                begin += page.size
            }
            return@runCatching out
        }
        if (!trimmed.startsWith("hub:toplist:")) return@runCatching emptyList<NeteaseTrack>()
        val topId = trimmed.removePrefix("hub:toplist:").toIntOrNull()
            ?: return@runCatching emptyList<NeteaseTrack>()
        val root = runCatching {
            musicu(
                cookie, "musicToplist.ToplistInfoServer", "GetDetail",
                JSONObject().put("topId", topId).put("offset", 0)
                    .put("num", 100).put("period", "")
            )
        }.getOrNull()
        val data = root?.optJSONObject("req")?.optJSONObject("data")
        val arr = data?.optJSONArray("songInfoList")
            ?: data?.optJSONArray("songList")
            ?: data?.optJSONArray("list")
        parseHubTracks(arr).ifEmpty {
            val legacy = runCatching {
                qqGetJson(
                    "https://c.y.qq.com/v8/fcg-bin/fcg_v8_toplist_cp.fcg" +
                        "?topid=$topId&tpl=3&page=detail&type=top&song_begin=0&song_num=100" +
                        "&g_tk=5381&format=json&inCharset=utf8&outCharset=utf-8&notice=0" +
                        "&platform=yqq.json&needNewCode=0",
                    cookie
                )
            }.getOrNull()
            parseHubTracks(legacy?.optJSONArray("songlist"))
        }
    }.getOrDefault(emptyList())

    fun searchMvs(keyword: String, cookie: String?): List<MusicMv> {
        fun stripTags(value: String): String =
            value.replace(Regex("<[^>]+>"), "").trim()
        fun parseItem(item: JSONObject): MusicMv? {
            val vid = item.optString("vid").ifBlank { item.optString("v_id") }
                .ifBlank { item.optString("mv_vid") }
                .ifBlank { item.optJSONObject("mv")?.optString("vid").orEmpty() }
            if (vid.isBlank()) return null
            val singers = item.optJSONArray("singers") ?: item.optJSONArray("singer")
            val names = mutableListOf<String>()
            if (singers != null) for (j in 0 until singers.length()) {
                singers.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }
                    ?.let { names.add(stripTags(it)) }
            }
            val duration = item.optLong("duration")
            return MusicMv(
                id = vid, source = "qq",
                title = stripTags(
                    item.optString("mvname").ifBlank { item.optString("title") }
                        .ifBlank { item.optString("name") }
                ),
                artist = names.joinToString(" / ")
                    .ifBlank { stripTags(item.optString("singername")) }
                    .ifBlank { stripTags(item.optString("singer_name")) },
                coverUrl = item.optString("pic").ifBlank { item.optString("picurl") }
                    .ifBlank { item.optString("cover") }.ifBlank { item.optString("mv_pic_url") }
                    .replace("http://", "https://"),
                durationMs = if (duration > 10000) duration else duration * 1000,
                playCount = item.optLong("play_count", item.optLong("playcnt", item.optLong("play_num"))),
                blockReason = stripTags(item.optString("msg"))
            )
        }
        val mobile = runCatching {
            musicu(
                cookie, "music.search.SearchCgiService", "DoSearchForQQMusicMobile",
                JSONObject().put("num_per_page", 30).put("page_num", 1)
                    .put("query", keyword).put("search_type", 4),
                ct = 11
            )
        }.getOrNull()
        val itemMv = mobile?.optJSONObject("req")?.optJSONObject("data")
            ?.optJSONObject("body")?.optJSONArray("item_mv")
        if (itemMv != null && itemMv.length() > 0) {
            return (0 until itemMv.length()).mapNotNull { i ->
                itemMv.optJSONObject(i)?.let { parseItem(it) }
            }
        }
        val root = runCatching {
            musicu(
                cookie, "music.search.SearchCgiService", "DoSearchForQQMusicDesktop",
                JSONObject().put("num_per_page", 30).put("page_num", 1)
                    .put("query", keyword).put("search_type", 4)
            )
        }.getOrNull() ?: return emptyList()
        val list = root.optJSONObject("req")?.optJSONObject("data")
            ?.optJSONObject("body")?.optJSONObject("mv")?.optJSONArray("list") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            list.optJSONObject(i)?.let { parseItem(it) }
        }
    }

    fun songMvVid(songMid: String, cookie: String?): String {
        if (songMid.isBlank()) return ""
        val url = "https://c.y.qq.com/v8/fcg-bin/fcg_play_single_song.fcg?songmid=$songMid" +
            "&tpl=yqq_song_detail&format=json&g_tk=5381&platform=yqq.json&needNewCode=0"
        val headers = mutableMapOf("Referer" to "https://y.qq.com/")
        val safe = safeCookie(cookie)
        if (safe.isNotBlank()) headers["Cookie"] = safe
        val resp = runCatching { request(url, headers = headers) }.getOrNull() ?: return ""
        val item = runCatching { JSONObject(resp.body) }.getOrNull()
            ?.optJSONArray("data")?.optJSONObject(0) ?: return ""
        return item.optJSONObject("mv")?.optString("vid").orEmpty()
            .ifBlank { item.optString("vid") }
            .ifBlank { item.optString("mv_vid") }
    }

    fun mvBlockReason(vid: String, cookie: String?): String {
        if (vid.isBlank()) return ""
        val root = runCatching {
            musicuAuth(
                cookie, "video.VideoDataServer", "get_video_info_batch",
                JSONObject().put("vidlist", JSONArray().put(vid))
                    .put("required", JSONArray().put("vid").put("msg").put("name"))
            )
        }.getOrNull() ?: return ""
        return root.optJSONObject("req")?.optJSONObject("data")
            ?.optJSONObject(vid)?.optString("msg").orEmpty().trim()
    }

    fun fetchMvUrl(vid: String, cookie: String?): String {
        if (vid.isBlank()) return ""
        val guid = UUID.randomUUID().toString().replace("-", "")
        val uin = normalizedUin(cookie)
        val key = musicKey(cookie)
        val values = parseCookie(cookie.orEmpty())
        val loginType = when {
            values["tmeLoginType"] in setOf("1", "2") -> values["tmeLoginType"]
            values["login_type"] in setOf("1", "2") -> values["login_type"]
            key.startsWith("W_X", ignoreCase = true) || !values["wxuin"].isNullOrBlank() -> "1"
            else -> "2"
        }
        fun fullUrl(raw: String): String {
            val url = raw.trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")) return ""
            val path = url.substringAfter("://").substringAfter('/', "")
            return if (path.isBlank()) "" else url.replace("http://", "https://")
        }
        for (format in listOf(264, 265)) {
            val comm = JSONObject()
                .put("cv", 4747474).put("ct", 24).put("format", "json")
                .put("inCharset", "utf-8").put("outCharset", "utf-8")
                .put("notice", 0).put("platform", "yqq.json").put("needNewCode", 1)
                .put("uin", uin).put("guid", guid.uppercase())
                .put("g_tk", gtk(key)).put("g_tk_new_20200303", gtk(key))
            if (key.isNotBlank()) {
                comm.put("authst", key)
                comm.put("tmeLoginType", loginType)
            }
            val payload = JSONObject().put("comm", comm)
                .put(
                    "req", JSONObject()
                        .put("module", "music.stream.MvUrlProxy")
                        .put("method", "GetMvUrls")
                        .put(
                            "param", JSONObject().put("vids", JSONArray().put(vid))
                                .put("request_type", 10003).put("guid", guid)
                                .put("videoformat", 1).put("format", format)
                                .put("dolby", 1).put("use_new_domain", 1).put("use_ipv6", 1)
                        )
                ).toString()
            val headers = mutableMapOf(
                "Referer" to "https://y.qq.com/", "Origin" to "https://y.qq.com",
                "Accept" to "application/json, text/plain, */*"
            )
            val safe = safeCookie(cookie)
            if (safe.isNotBlank()) headers["Cookie"] = safe
            val resp = runCatching {
                request(
                    "https://u.y.qq.com/cgi-bin/musicu.fcg", method = "POST", body = payload,
                    contentType = "application/x-www-form-urlencoded", headers = headers
                )
            }.getOrNull() ?: continue
            val root = runCatching { JSONObject(resp.body) }.getOrNull() ?: continue
            val data = root.optJSONObject("req")?.optJSONObject("data")?.optJSONObject(vid) ?: continue
            var best = ""
            var bestScore = -1
            var bestFileType = -1
            val tierCodes = mutableListOf<String>()
            for (kind in listOf("mp4", "hls")) {
                val arr = data.optJSONArray(kind) ?: continue
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    tierCodes.add("$kind${item.optInt("filetype")}:${item.optInt("code")}")
                    if (item.optInt("code") != 0) continue
                    val urls = mutableListOf<String>()
                    for (field in listOf("freeflow_url", "comm_url", "url")) {
                        val extra = item.optJSONArray(field)
                        if (extra != null) for (j in 0 until extra.length()) {
                            fullUrl(extra.optString(j)).takeIf { it.isNotBlank() }?.let { urls.add(it) }
                        }
                        fullUrl(item.optString(field)).takeIf { it.isNotBlank() }?.let { urls.add(it) }
                    }
                    fullUrl(item.optString("validUrl")).takeIf { it.isNotBlank() }?.let { urls.add(it) }
                    fullUrl(item.optString("m3u8")).takeIf { it.isNotBlank() }?.let { urls.add(it) }
                    val chosen = urls.lastOrNull { !it.contains("://mv6.") }
                        ?: urls.lastOrNull() ?: continue
                    val score = item.optInt("filetype", item.optInt("newFileType")) +
                        if (kind == "mp4") 1000 else 0
                    if (score > bestScore) {
                        bestScore = score
                        best = chosen
                        bestFileType = item.optInt("filetype")
                    }
                }
            }
            AppLog.event(
                AppLog.PLAY, "mv_url", "platform" to "qq", "vid" to vid,
                "format" to format, "http" to resp.code,
                "reqCode" to (root.optJSONObject("req")?.optInt("code") ?: -1),
                "svpFlag" to data.optInt("svp_flag"),
                "tiers" to tierCodes.joinToString(","),
                "chosenFileType" to bestFileType,
                "chosenHost" to best.substringAfter("://").substringBefore('/'),
                "loggedIn" to (uin != "0" && key.isNotBlank())
            )
            if (best.isNotBlank()) return best
        }
        return ""
    }

}
