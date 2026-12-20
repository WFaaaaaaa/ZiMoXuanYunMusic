package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

data class SongComment(
    val nick: String,
    val avatar: String,
    val content: String,
    val likeCount: Long,
    val timeText: String
)

object Comments {
    private fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun md5Hex(v: String) =
        MessageDigest.getInstance("MD5").digest(v.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun timeText(ms: Long): String {
        if (ms <= 0) return ""
        return SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(java.util.Date(ms))
    }

    fun platformName(source: String): String = when (source) {
        "netease" -> "网易云"
        "qq" -> "QQ音乐"
        "kugou" -> "酷狗"
        "kugou_concept" -> "酷狗概念版"
        "kuwo" -> "酷我"
        "bilibili" -> "哔哩哔哩"
        "soda" -> "汽水音乐"
        "bodian" -> "波点音乐"
        "huawei" -> "华为音乐"
        "apple" -> "Apple Music"
        "spotify" -> "Spotify"
        "youtube" -> "YouTube Music"
        "local" -> "本地音乐"
        else -> source
    }

    fun supported(source: String): Boolean =
        source in setOf("netease", "qq", "kugou", "kugou_concept", "kuwo", "bilibili")

    // 只取当前歌曲所属平台的评论，不跨平台匹配。返回 评论列表 to 是否还有下一页
    fun fetch(
        source: String, neteaseId: Long?, qqMid: String, extraId: String,
        hot: Boolean, page: Int
    ): Pair<List<SongComment>, Boolean> = runCatching {
        when (source) {
            "netease" -> netease(neteaseId ?: 0L, hot, page)
            "qq" -> qq(qqMid, hot, page)
            "kugou", "kugou_concept" -> kugou(extraId.substringBefore("|"), hot, page)
            "kuwo" -> kuwo(extraId.substringBefore("|"), hot, page)
            "bilibili" -> bilibili(extraId, hot, page)
            else -> emptyList<SongComment>() to false
        }
    }.getOrDefault(emptyList<SongComment>() to false)

    private fun netease(id: Long, hot: Boolean, page: Int): Pair<List<SongComment>, Boolean> {
        if (id <= 0) return emptyList<SongComment>() to false
        val limit = 20
        val root = JSONObject(
            get(
                "https://music.163.com/api/v1/resource/comments/R_SO_4_$id?limit=$limit&offset=${page * limit}",
                mapOf("Referer" to "https://music.163.com")
            )
        )
        val arr = if (hot) root.optJSONArray("hotComments") else root.optJSONArray("comments")
        val list = parseArray(arr) { o ->
            val user = o.optJSONObject("user")
            SongComment(
                nick = user?.optString("nickname").orEmpty().ifBlank { "网易云用户" },
                avatar = user?.optString("avatarUrl").orEmpty().replace("http://", "https://"),
                content = o.optString("content"),
                likeCount = o.optLong("likedCount"),
                timeText = timeText(o.optLong("time"))
            )
        }
        val total = root.optLong("total")
        return list to (!hot && (page + 1) * limit < total)
    }

    private val qqIdCache = mutableMapOf<String, Long>()

    private fun qq(mid: String, hot: Boolean, page: Int): Pair<List<SongComment>, Boolean> {
        if (mid.isBlank()) return emptyList<SongComment>() to false
        val songId = qqIdCache[mid] ?: (QqMusic.fetchSongDetail(mid)?.id ?: 0L).also {
            if (it > 0) qqIdCache[mid] = it
        }
        if (songId <= 0) return emptyList<SongComment>() to false
        val root = JSONObject(
            get(
                "https://c.y.qq.com/base/fcgi-bin/fcg_global_comment_h5.fcg?biztype=1&topid=$songId" +
                    "&cmd=8&pagenum=$page&pagesize=20&needmusiccrit=0&format=json",
                mapOf("Referer" to "https://y.qq.com")
            )
        )
        val section = if (hot) root.optJSONObject("hot_comment") else root.optJSONObject("comment")
        val list = parseArray(section?.optJSONArray("commentlist")) { o ->
            SongComment(
                nick = o.optString("nick").ifBlank { "QQ音乐用户" },
                avatar = o.optString("avatarurl").replace("http://", "https://"),
                content = o.optString("rootcommentcontent"),
                likeCount = o.optLong("praisenum"),
                timeText = timeText(o.optLong("time") * 1000)
            )
        }
        val total = section?.optLong("commenttotal") ?: 0L
        return list to ((page + 1) * 20 < total)
    }

    private fun kugou(hash: String, hot: Boolean, page: Int): Pair<List<SongComment>, Boolean> {
        if (hash.isBlank()) return emptyList<SongComment>() to false
        val rank = if (hot) "topliked" else "newest"
        val params = linkedMapOf(
            "dfid" to "0", "mid" to "16249512204336365674023395779019",
            "clienttime" to System.currentTimeMillis().toString(), "uuid" to "0",
            "extdata" to hash, "appid" to "1005",
            "code" to "fc4be23b4e972707f36b8a828a93ba8a", "schash" to hash,
            "clientver" to "11409", "p" to (page + 1).toString(), "clienttoken" to "",
            "pagesize" to "20", "ver" to "10", "kugouid" to "0"
        )
        val salt = "OIlwieks28dk2k092lksi2UIkp"
        params["signature"] = md5Hex(
            salt + params.entries.sortedBy { it.key }.joinToString("") { "${it.key}=${it.value}" } + salt
        )
        val query = params.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        val root = JSONObject(get("http://m.comment.service.kugou.com/r/v1/rank/$rank?$query"))
        val list = parseArray(root.optJSONArray("list")) { o ->
            SongComment(
                nick = o.optString("user_name").ifBlank { "酷狗用户" },
                avatar = o.optString("user_pic").replace("http://", "https://"),
                content = o.optString("content"),
                likeCount = o.optJSONObject("like")?.optLong("count") ?: 0L,
                timeText = o.optString("addtime").substringBefore(" ")
            )
        }
        val total = root.optLong("count")
        return list to ((page + 1) * 20 < total)
    }

    private fun kuwo(rid: String, hot: Boolean, page: Int): Pair<List<SongComment>, Boolean> {
        if (rid.isBlank()) return emptyList<SongComment>() to false
        val type = if (hot) "get_rec_comment" else "get_comment"
        val root = JSONObject(
            get(
                "http://ncomment.kuwo.cn/com.s?f=web&type=$type&aapiver=1&prod=kwplayer_ar_10.5.2.0" +
                    "&digest=15&sid=$rid&start=${page * 20}&msgflag=1&count=20&newver=3&uid=0",
                mapOf("User-Agent" to "Dalvik/2.1.0 (Linux; U; Android 9;)")
            )
        )
        val arr = if (hot) root.optJSONArray("hot_comments") else root.optJSONArray("comments")
        val list = parseArray(arr) { o ->
            SongComment(
                nick = o.optString("u_name").ifBlank { "酷我用户" },
                avatar = o.optString("u_pic").replace("http://", "https://"),
                content = o.optString("msg").replace("\\n", "\n"),
                likeCount = o.optString("like_num").toLongOrNull() ?: 0L,
                timeText = timeText((o.optString("time").toLongOrNull() ?: 0L) * 1000)
            )
        }
        val total = if (hot) root.optLong("hot_comments_counts") else root.optLong("comments_counts")
        return list to ((page + 1) * 20 < total)
    }

    private val biliAidCache = mutableMapOf<String, Long>()

    private fun bilibili(extraId: String, hot: Boolean, page: Int): Pair<List<SongComment>, Boolean> {
        val bvid = Regex("BV[0-9A-Za-z]+").find(extraId)?.value ?: return emptyList<SongComment>() to false
        val aid = biliAidCache[bvid] ?: run {
            val root = JSONObject(
                get(
                    "https://api.bilibili.com/x/web-interface/view?bvid=$bvid",
                    mapOf("Referer" to "https://www.bilibili.com")
                )
            )
            (root.optJSONObject("data")?.optLong("aid") ?: 0L).also {
                if (it > 0) biliAidCache[bvid] = it
            }
        }
        if (aid <= 0) return emptyList<SongComment>() to false
        val sort = if (hot) 2 else 0
        val root = JSONObject(
            get(
                "https://api.bilibili.com/x/v2/reply?type=1&oid=$aid&pn=${page + 1}&ps=20&sort=$sort",
                mapOf("Referer" to "https://www.bilibili.com")
            )
        )
        val data = root.optJSONObject("data")
        val list = parseArray(data?.optJSONArray("replies")) { o ->
            val member = o.optJSONObject("member")
            SongComment(
                nick = member?.optString("uname").orEmpty().ifBlank { "哔哩哔哩用户" },
                avatar = member?.optString("avatar").orEmpty().replace("http://", "https://"),
                content = o.optJSONObject("content")?.optString("message").orEmpty(),
                likeCount = o.optLong("like"),
                timeText = timeText(o.optLong("ctime") * 1000)
            )
        }
        val count = data?.optJSONObject("page")?.optLong("count") ?: 0L
        return list to ((page + 1) * 20 < count)
    }

    private fun parseArray(arr: JSONArray?, map: (JSONObject) -> SongComment): List<SongComment> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let(map)?.takeIf { it.content.isNotBlank() }
        }
    }
}
