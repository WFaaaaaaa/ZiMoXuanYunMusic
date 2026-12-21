package com.youyun.zymusic

data class MusicMv(
    val id: String,
    val source: String,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val durationMs: Long = 0,
    val playCount: Long = 0,
    var blockReason: String = ""
)

object MusicMvResolver {
    fun search(keyword: String, sources: List<String>, neteaseCookie: String?, qqCookie: String?): List<MusicMv> {
        val perSource = mutableListOf<Pair<String, List<MusicMv>>>()
        if ("netease" in sources) {
            perSource += "netease" to
                runCatching { Netease.searchMvs(keyword, neteaseCookie) }.getOrDefault(emptyList())
        }
        if ("qq" in sources) {
            perSource += "qq" to
                runCatching { QqMusic.searchMvs(keyword, qqCookie) }.getOrDefault(emptyList())
        }
        if ("kugou" in sources) {
            perSource += "kugou" to
                runCatching { Platforms.kugouSearchMvs(keyword) }.getOrDefault(emptyList())
        }
        if ("kugou_concept" in sources) {
            perSource += "kugou_concept" to
                runCatching { Platforms.kugouSearchMvs(keyword, true) }.getOrDefault(emptyList())
        }
        AppLog.event(
            AppLog.PLAY, "mv_search",
            "keyword" to keyword,
            "counts" to perSource.joinToString(",") { "${it.first}=${it.second.size}" }
        )
        val result = mutableListOf<MusicMv>()
        val seen = mutableSetOf<String>()
        var index = 0
        while (perSource.any { index < it.second.size }) {
            for ((_, list) in perSource) {
                val mv = list.getOrNull(index) ?: continue
                if (seen.add(mv.source + ":" + mv.id)) result.add(mv)
            }
            index++
        }
        return result
    }

    fun playUrl(mv: MusicMv, neteaseCookie: String?, qqCookie: String?): String =
        when (mv.source) {
            "qq" -> QqMusic.fetchMvUrl(mv.id, qqCookie).also { url ->
                if (url.isBlank() && mv.blockReason.isBlank()) {
                    mv.blockReason = runCatching { QqMusic.mvBlockReason(mv.id, qqCookie) }
                        .getOrDefault("")
                }
            }
            "kugou", "kugou_concept" -> Platforms.kugouMvUrl(mv.id)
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
