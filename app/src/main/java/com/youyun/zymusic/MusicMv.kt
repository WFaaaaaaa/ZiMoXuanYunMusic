package com.youyun.zymusic

data class MusicMv(
    val id: String,
    val source: String,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val durationMs: Long = 0,
    val playCount: Long = 0
)

object MusicMvResolver {
    fun search(keyword: String, sources: List<String>, neteaseCookie: String?, qqCookie: String?): List<MusicMv> {
        val result = mutableListOf<MusicMv>()
        if ("netease" in sources) {
            result += runCatching { Netease.searchMvs(keyword, neteaseCookie) }.getOrDefault(emptyList())
        }
        if ("qq" in sources) {
            result += runCatching { QqMusic.searchMvs(keyword, qqCookie) }.getOrDefault(emptyList())
        }
        return result.distinctBy { it.source + ":" + it.id }
    }

    fun playUrl(mv: MusicMv, neteaseCookie: String?, qqCookie: String?): String =
        when (mv.source) {
            "qq" -> QqMusic.fetchMvUrl(mv.id, qqCookie)
            else -> Netease.fetchMvUrl(mv.id.toLongOrNull() ?: 0L, neteaseCookie)
        }

    fun forCurrentSong(
        source: String,
        neteaseId: Long?,
        qqMid: String,
        title: String,
        artist: String,
        neteaseCookie: String?,
        qqCookie: String?
    ): MusicMv? {
        if (source == "qq" || (source.isBlank() && qqMid.isNotBlank())) {
            val vid = runCatching { QqMusic.songMvVid(qqMid, qqCookie) }.getOrDefault("")
            if (vid.isNotBlank()) return MusicMv(vid, "qq", title, artist, "")
            return search("$title $artist", listOf("qq"), neteaseCookie, qqCookie)
                .firstOrNull { title.isBlank() || it.title.contains(title, true) || title.contains(it.title, true) }
        }
        if (source == "netease" || source.isBlank()) {
            val mvId = neteaseId?.let { runCatching { Netease.songMvId(it, neteaseCookie) }.getOrDefault(0L) } ?: 0L
            if (mvId > 0) return MusicMv(mvId.toString(), "netease", title, artist, "")
            return search("$title $artist", listOf("netease"), neteaseCookie, qqCookie)
                .firstOrNull { title.isBlank() || it.title.contains(title, true) || title.contains(it.title, true) }
        }
        return search("$title $artist", listOf("netease", "qq"), neteaseCookie, qqCookie)
            .firstOrNull { title.isBlank() || it.title.contains(title, true) || title.contains(it.title, true) }
    }
}
