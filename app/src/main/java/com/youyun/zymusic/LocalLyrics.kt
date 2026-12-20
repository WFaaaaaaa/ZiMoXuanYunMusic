package com.youyun.zymusic

import android.content.Context
import java.security.MessageDigest

object LocalLyrics {
private fun norm(value: String): String = value.lowercase()
.replace(Regex("[\\s\\-_/·・,，.。!！?？'\"“”‘’()（）\\[\\]]"), "")

private fun cleanTitle(title: String): String = title
.replace(Regex("(?i)\\.(mp3|flac|m4a|aac|ogg|wav|ape|wma)$"), "")
.substringBefore("(").substringBefore("（").trim()

private fun cleanArtist(artist: String): String = artist
.substringBefore("/").substringBefore("、").substringBefore("&").trim()
.takeIf { it.isNotBlank() && it!= "<unknown>" && it!= "未知歌手"}.orEmpty()

private fun cacheKey(title: String, artist: String, durationMs: Long): String {
val raw = norm(cleanTitle(title)) + "|" + norm(cleanArtist(artist)) + "|" + (durationMs / 1000)
val digest = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
return "local_lyrics_" + digest.joinToString("") { "%02x".format(it.toInt() and 0xff)}
}

private fun toLrc(lines: List<Netease.LyricLine>): String = lines.joinToString("\n") { line ->
val stamp = "[%02d:%02d.%02d]".format(
line.timeMs / 60000, (line.timeMs / 1000) % 60, (line.timeMs % 1000) / 10
)
if (line.translation.isBlank()) stamp + line.text
else stamp + line.text + "\n" + stamp + line.translation
}

fun cached(context: Context, title: String, artist: String, durationMs: Long): List<Netease.LyricLine> {
val text = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
.getString(cacheKey(title, artist, durationMs), "").orEmpty()
return if (text.isBlank()) emptyList() else Platforms.parseLrc(text)
}

fun clearCache(context: Context, title: String, artist: String, durationMs: Long) {
context.getSharedPreferences("zymusic", Context.MODE_PRIVATE).edit()
.remove(cacheKey(title, artist, durationMs)).apply()
}

fun match(
context: Context,
title: String,
artist: String,
durationMs: Long,
neteaseCookie: String = "",
qqCookie: String = "",
force: Boolean = false
): List<Netease.LyricLine> {
if (title.isBlank()) return emptyList()
if (!force) {
val hit = cached(context, title, artist, durationMs)
if (hit.isNotEmpty()) return hit
}
val cleanT = cleanTitle(title)
val cleanA = cleanArtist(artist)
val keyword = listOf(cleanT, cleanA).filter { it.isNotBlank()}.joinToString(" ")
val candidates = mutableListOf<NeteaseTrack>()
candidates += runCatching { Netease.searchSongs(keyword, neteaseCookie.ifBlank { null})}.getOrDefault(emptyList())
candidates += runCatching { QqMusic.searchSongs(keyword, qqCookie.ifBlank { null})}.getOrDefault(emptyList())
candidates += runCatching { Platforms.kuwoSearch(keyword)}.getOrDefault(emptyList())
candidates += runCatching { Platforms.kugouSearch(keyword)}.getOrDefault(emptyList())
fun score(c: NeteaseTrack): Int {
var s = 0
val ct = norm(cleanTitle(c.name))
val lt = norm(cleanT)
if (ct == lt) s += 100 else if (ct.contains(lt) || lt.contains(ct)) s += 40 else return -1
if (cleanA.isNotBlank()) {
val ca = norm(c.artists)
val la = norm(cleanA)
if (ca.contains(la) || la.contains(ca.substringBefore("/"))) s += 60
else if (norm(artist).isNotBlank() && ca.split("/").any { norm(artist).contains(it)}) s += 30
else s -= 50
}
if (durationMs > 0 && c.durationMs > 0) {
val diff = kotlin.math.abs(c.durationMs - durationMs)
s += when {
diff <= 3000 -> 30
diff <= 8000 -> 15
diff <= 20000 -> 0
else -> -40
}
}
return s
}
val ranked = candidates.map { it to score(it)}.filter { it.second >= 60}
.sortedByDescending { it.second}.map { it.first}
var lines: List<Netease.LyricLine> = emptyList()
for (c in ranked.take(4)) {
lines = runCatching {
when {
c.source == "qq" || c.qqMid.isNotBlank() ->
QqMusic.fetchLyrics(c.qqMid, qqCookie.ifBlank { null})
c.source == "kuwo" -> Platforms.kuwoLyrics(c.extraId, c.name, c.artists)
c.source == "kugou" || c.source == "kugou_concept" ->
Platforms.kugouLyrics(c.name, c.artists, c.extraId, c.durationMs)
c.id > 0 -> Netease.fetchLyrics(c.id, neteaseCookie.ifBlank { null})
else -> emptyList()
}
}.getOrDefault(emptyList())
if (lines.isNotEmpty()) break
}
if (lines.isEmpty()) {
lines = runCatching { BuiltinSource.fetchLyrics(cleanT, cleanA.ifBlank { artist})}
.getOrDefault(emptyList())
}
if (lines.isNotEmpty()) {
context.getSharedPreferences("zymusic", Context.MODE_PRIVATE).edit()
.putString(cacheKey(title, artist, durationMs), toLrc(lines)).apply()
AppLog.event(AppLog.PLAY, "local_lyrics_matched", "title" to title, "lines" to lines.size, "force" to force)
} else {
AppLog.event(AppLog.PLAY, "local_lyrics_no_match", "title" to title, "force" to force)
}
return lines
}
}
