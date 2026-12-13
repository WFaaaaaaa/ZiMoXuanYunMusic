package com.youyun.zymusic

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class BuiltinPlayResult(val url: String?, val error: String = "", val qualityLabel: String = "内置音源")

object BuiltinSource {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    fun fetchSongUrl(platform: String, songId: String): BuiltinPlayResult {
        if (platform != "netease" && platform != "qq") {
            return BuiltinPlayResult(null, "内置音源不支持该平台")
        }
        if (songId.isBlank()) return BuiltinPlayResult(null, "内置音源缺少歌曲 ID")
        val url = "https://music.api.xfyun.club/api/v1/music/song?platform=" +
            URLEncoder.encode(platform, "UTF-8") + "&songId=" + URLEncoder.encode(songId, "UTF-8")
        return runCatching {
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
            if (code != 200 || body.isBlank()) {
                return@runCatching BuiltinPlayResult(null, "内置音源请求失败（HTTP $code）")
            }
            val json = JSONObject(body)
            if (json.optInt("code", -1) != 200) {
                val msg = json.optString("msg").ifBlank { json.optString("message") }
                return@runCatching BuiltinPlayResult(
                    null,
                    "内置音源解析失败" + if (msg.isBlank()) "" else "：$msg"
                )
            }
            val data = json.optJSONObject("data")
            val src = data?.optString("src").orEmpty()
            if (src.isBlank() || src == "null") {
                return@runCatching BuiltinPlayResult(null, "内置音源也没有这首歌的播放地址")
            }
            BuiltinPlayResult(src, qualityLabel = labelFor(platform, src))
        }.getOrElse {
            BuiltinPlayResult(null, "内置音源连接失败：${it.message ?: "网络异常"}")
        }
    }

    private fun labelFor(platform: String, src: String): String {
        if (platform == "qq") {
            return when {
                src.contains("/F000") -> "内置音源 · 无损"
                src.contains("/M800") -> "内置音源 · 320kbps"
                src.contains("/M500") -> "内置音源 · 128kbps"
                src.contains("/C400") -> "内置音源 · 96kbps"
                else -> "内置音源"
            }
        }
        return "内置音源"
    }
}
