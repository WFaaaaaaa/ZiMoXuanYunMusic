package com.youyun.zymusic

import io.github.zennmn.lyrickt.TtmlLyricsParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object AmllLyrics {
    suspend fun duetLines(
        source: String,
        id: String,
        official: List<Netease.LyricLine>
    ): List<Netease.LyricLine>? = runCatching {
        if (id.isBlank() || (source != "netease" && source != "qq")) return@runCatching null
        val url = "https://zymusic.cv/api/?action=amll/ttml&source=" + source +
            "&id=" + URLEncoder.encode(id, "UTF-8")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 20000
        conn.setRequestProperty("User-Agent", "ZYMusic")
        if (conn.responseCode != 200) {
            conn.disconnect()
            return@runCatching null
        }
        val xml = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        if (!xml.contains("<tt")) return@runCatching null
        val song = TtmlLyricsParser.parse(xml)
        val agentIds = song.lines.mapNotNull { (it.agent ?: it.main.agent)?.takeIf { a -> a.isNotBlank() } }
        val singers = agentIds.filter { song.agents[it]?.type != "group" }.distinct()
        if (singers.size != 2) return@runCatching null
        val right = if (song.agents[singers[0]]?.type == "other" &&
            song.agents[singers[1]]?.type != "other"
        ) singers[0] else singers[1]
        var lines = song.lines.mapNotNull { line ->
            val text = line.main.text.ifBlank {
                line.main.tokens.joinToString("") { it.text }
            }.trim()
            if (text.isBlank()) return@mapNotNull null
            val agent = line.agent ?: line.main.agent
            Netease.LyricLine(
                timeMs = line.begin,
                text = text,
                translation = line.main.translation,
                syllables = line.main.tokens.filter { it.text.isNotBlank() }.map {
                    Netease.LyricSyllable(it.text, it.begin, it.end.coerceAtLeast(it.begin + 1))
                },
                pronunciation = line.main.pronunciation,
                durationMs = (line.end - line.begin).coerceAtLeast(0),
                duetRight = if (agent in singers) agent == right else null
            )
        }.sortedBy { it.timeMs }
        if (lines.size < 3 || lines.none { it.duetRight == true } || lines.none { it.duetRight == false }) {
            return@runCatching null
        }
        if (official.isNotEmpty()) {
            val offsets = lines.mapNotNull { line ->
                val match = official.minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
                if (match != null && kotlin.math.abs(match.timeMs - line.timeMs) <= 3000) {
                    match.timeMs - line.timeMs
                } else null
            }.sorted()
            val median = offsets.getOrNull(offsets.size / 2) ?: 0L
            if (median != 0L && kotlin.math.abs(median) <= 3000) {
                lines = lines.map { line ->
                    line.copy(
                        timeMs = (line.timeMs + median).coerceAtLeast(0),
                        syllables = line.syllables.map {
                            it.copy(
                                startMs = (it.startMs + median).coerceAtLeast(0),
                                endMs = (it.endMs + median).coerceAtLeast(1)
                            )
                        }
                    )
                }
            }
        }
        AppLog.event(AppLog.PLAY, "amll_duet_lyrics", "source" to source, "lines" to lines.size)
        lines
    }.getOrNull()
}
