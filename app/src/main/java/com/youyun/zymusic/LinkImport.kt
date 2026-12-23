package com.youyun.zymusic

import android.content.Context

object LinkImport {
    private fun hashId(raw: String): Long =
        raw.hashCode().toLong().let { if (it <= 0) -it + 1 else it }

    fun resolve(
        context: Context,
        rawText: String,
        neteaseCookie: String,
        qqCookie: String
    ): List<NeteaseTrack> {
        val raw = rawText.trim()
        if (raw.isBlank()) return emptyList()
        val shortHosts = listOf(
            "t1.kugou.com", "t3.kugou.com", "t4.kugou.com", "163cn.tv", "b23.tv",
            "bili2233.cn", "c.migu.cn", "qishui.douyin.com", "spotify.link",
            "spotify.app.link", "youtu.be", "apple.co", "c.y.qq.com"
        )
        if (shortHosts.any { raw.contains(it) }) {
            val expanded = Netease.expandShareLink(raw)
            if (expanded != raw) matchKnown(expanded, context)?.let { return it }
        }
        matchKnown(raw, context)?.let { return it }
        val text = Netease.expandShareLink(raw)
        if (text != raw) matchKnown(text, context)?.let { return it }
        return when {
            Bilibili.isBiliLink(text) -> Bilibili.fetchTracks(text)
            text.contains("qq.com") -> {
                val dissId = Regex("""(?:disstid=|dissid=|playlist/)(\d+)""").find(text)
                    ?.groupValues?.get(1)?.toLongOrNull()
                val songMid = Regex("""(?:songDetail/|songmid=|mid=)([A-Za-z0-9]{10,})""").find(text)
                    ?.groupValues?.get(1)
                when {
                    dissId != null && dissId > 0 ->
                        QqMusic.fetchPlaylistTracks(dissId, qqCookie.ifBlank { null })
                    !songMid.isNullOrBlank() -> listOfNotNull(QqMusic.fetchSongDetail(songMid))
                    else -> emptyList()
                }
            }
            else -> {
                val playlistId = Regex("""(?:playlist\?id=|playlist/)(\d+)""").find(text)
                    ?.groupValues?.get(1)?.toLongOrNull()
                val songId = Regex("""(?:song\?id=|song/)(\d+)""").find(text)
                    ?.groupValues?.get(1)?.toLongOrNull()
                    ?: Regex("""id=(\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull()
                    ?: text.toLongOrNull()
                when {
                    playlistId != null && playlistId > 0 ->
                        Netease.fetchPlaylistTracks(playlistId, neteaseCookie)
                    songId != null && songId > 0 ->
                        listOfNotNull(Netease.fetchSongDetail(songId, neteaseCookie.ifBlank { null }))
                    else -> emptyList()
                }
            }
        }
    }

    private fun matchKnown(text: String, context: Context): List<NeteaseTrack>? {
        fun find(pattern: String): String? =
            Regex(pattern).find(text)?.groupValues?.get(1)
        return when {
            text.contains("kugou.com") -> {
                val concept = text.contains("h5.kugou.com/v2/") ||
                    text.contains("appid=3116") || text.contains("concept")
                val gcid = find("""kugou\.com/songlist/(gcid_[A-Za-z0-9]+)""")
                val specialId = find("""(?:kugou\.com/yy/special/single/|kugou\.com/plist/list/|specialid=)(\d+)""")
                    ?.toLongOrNull()
                    ?: gcid?.let { Platforms.kugouGcidSpecialId(it) }
                val hash = find("""[?&#]hash=([0-9A-Fa-f]{32})""")
                val albumId = find("""[?&#]album_id=(\d+)""").orEmpty()
                val albumAudioId = find("""[?&#]album_audio_id=(\d+)""")?.toLongOrNull() ?: 0L
                when {
                    specialId != null && specialId > 0 ->
                        Platforms.kugouPlaylistTracks(specialId, concept)
                    hash != null -> listOfNotNull(
                        Platforms.kugouSongByHash(hash, albumId, albumAudioId, concept)
                            ?: Platforms.kugouSongFromSharePage(
                                Regex("""https?://[^\s，。；、）)】"']+""").find(text)?.value ?: text,
                                concept
                            )
                    )
                    else -> listOfNotNull(
                        Platforms.kugouSongFromSharePage(
                            Regex("""https?://[^\s，。；、）)】"']+""").find(text)?.value ?: text,
                            concept
                        )
                    )
                }
            }
            text.contains("kuwo.cn") && !text.contains("bodian") -> {
                val pid = find("""kuwo\.cn/(?:newh5app/)?(?:playlist_detail|playlist|songlist)/(\d+)""")?.toLongOrNull()
                    ?: find("""[?&#](?:pid|playlistId|playlist_id)=(\d+)""")?.toLongOrNull()
                val rid = find("""kuwo\.cn/(?:newh5app/)?(?:play_detail|yinyue|song)/(\d+)""")
                    ?: find("""[?&#](?:rid|musicId|musicid)=(\d+)""")
                when {
                    pid != null -> Platforms.kuwoPlaylistTracks(pid)
                    rid != null -> listOfNotNull(Platforms.kuwoSongDetail(rid))
                    else -> emptyList()
                }
            }
            Douyin.isDouyinLink(text) -> Douyin.fetchTracks(text)
            text.contains("qishui") || text.contains("music.douyin.com") -> {
                val playlistId = find("""share/playlist\?[^#]*playlist_id=(\d+)""")
                val trackId = find("""share/track\?[^#]*track_id=(\d+)""")
                    ?: find("""douyin\.com/qishui/song/(\d+)""")
                when {
                    playlistId != null -> Platforms.sodaPlaylistTracks(playlistId)
                    trackId != null -> listOfNotNull(Platforms.sodaSongDetail(trackId))
                    else -> emptyList()
                }
            }
            text.contains("h5app.kuwo.cn/m/bodian") -> {
                val playlistId = find("""collection\.html\?[^#]*playlistId=(\d+)""")?.toLongOrNull()
                val source = find("""collection\.html\?[^#]*source=(\d+)""") ?: "4"
                val musicId = find("""playMusic\.html\?[^#]*musicId=(\d+)""")?.toLongOrNull()
                when {
                    playlistId != null -> Bodian.playlistTracks(playlistId, source)
                    musicId != null -> listOfNotNull(Bodian.songDetail(musicId))
                    else -> emptyList()
                }
            }
            text.contains("migu.cn") || text.contains("mgmusic://") -> {
                val playlistId = find("""music\.migu\.cn/v5/#/playlist\?[^#]*playlistId=(\d+)""")
                    ?.toLongOrNull()
                    ?: find("""music\.migu\.cn/v3/music/playlist/(\d+)""")?.toLongOrNull()
                    ?: find("""song-list-info\?id=(\d+)""")?.toLongOrNull()
                val contentId = find("""h5\.nf\.migu\.cn/app/v[34]/p/share/song/index\.html\?[^#]*id=(\d{15,})""")
                when {
                    playlistId != null -> Migu.playlistTracks(playlistId)
                    contentId != null -> listOfNotNull(Migu.songDetailByContentId(contentId))
                    else -> emptyList()
                }
            }
            text.contains("music.91q.com") || text.contains("music.taihe.com") -> {
                val playlistId = find("""(?:music\.91q\.com|music\.taihe\.com)/songlist/(\d+)""")
                    ?.toLongOrNull()
                val tsid = find("""music\.91q\.com/song/(T\d+)""")
                val album = find("""music\.91q\.com/album/(P\d+)""")
                val artist = find("""music\.91q\.com/artist/(A\d+)""")
                when {
                    playlistId != null -> Qianqian.playlistTracks(playlistId)
                    tsid != null -> listOfNotNull(Qianqian.songDetail(tsid))
                    album != null -> Qianqian.albumTracks(album)
                    artist != null -> Qianqian.artistTracks(artist)
                    else -> emptyList()
                }
            }
            text.contains("music.apple.com") || text.contains("itunes.apple.com") -> {
                val songId = find("""apple\.com/[^?#]*[?&]i=(\d+)""")
                    ?: find("""apple\.com/(?:[a-z]{2}/)?song/(?:[^/?#]+/)?(\d+)""")
                val playlistId = find(
                    """apple\.com/(?:[a-z]{2}/)?playlist/(?:[^/?#]+/)?(?:id)?(pl\.(?:u-)?[A-Za-z0-9_-]+)"""
                )
                val albumId = find("""apple\.com/(?:[a-z]{2}/)?album/(?:[^/?#]+/)?(?:id)?(\d+)""")
                val artistId = find("""apple\.com/(?:[a-z]{2}/)?artist/(?:[^/?#]+/)?(\d+)""")
                when {
                    songId != null -> listOfNotNull(AppleMusic.songById(context, songId))
                    playlistId != null -> AppleMusic.playlistTracks(context, "catalog:$playlistId")
                    albumId != null -> AppleMusic.albumTracks(context, albumId)
                    artistId != null -> AppleMusic.artistTopSongs(context, artistId)
                    else -> emptyList()
                }
            }
            text.contains("youtube.com") || text.contains("youtu.be") -> {
                val videoId = find(
                    """(?:youtube\.com/(?:watch\?[^#]*\bv=|shorts/|embed/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})"""
                )
                val listId = find("""[?&]list=([A-Za-z0-9_-]+)""")
                val browseId = find("""music\.youtube\.com/browse/(MPREb_[A-Za-z0-9_-]+)""")
                val channelId = find("""music\.youtube\.com/channel/(UC[A-Za-z0-9_-]{22})""")
                when {
                    videoId != null -> listOfNotNull(YouTubeMusic.fetchSong(videoId))
                    browseId != null -> YouTubeMusic.browseTracks(browseId)
                    channelId != null -> YouTubeMusic.browseTracks(channelId)
                    listId != null && listId !in listOf("LL", "LM") ->
                        YouTubeMusic.playlistTracks(listId)
                    else -> emptyList()
                }
            }
            text.contains("spotify.com") || text.contains("spotify:") -> {
                val m = Regex(
                    """spotify\.com/(?:intl-[a-z]{2}(?:-[a-z]{2})?/)?(?:embed/)?(track|album|playlist|artist)/([A-Za-z0-9]{22})"""
                ).find(text) ?: Regex("""spotify:(track|album|playlist|artist):([A-Za-z0-9]{22})""").find(text)
                val userPlaylist = find("""spotify\.com/user/[^/?#]+/playlist/([A-Za-z0-9]{22})""")
                when {
                    userPlaylist != null -> Spotify.playlistTracks(context, userPlaylist)
                    m == null -> emptyList()
                    m.groupValues[1] == "track" ->
                        listOfNotNull(Spotify.trackById(context, m.groupValues[2]))
                    m.groupValues[1] == "album" -> Spotify.albumTracks(context, m.groupValues[2])
                    m.groupValues[1] == "playlist" -> Spotify.playlistTracks(context, m.groupValues[2])
                    else -> Spotify.artistTopSongs(context, m.groupValues[2])
                }
            }
            else -> null
        }
    }
}
