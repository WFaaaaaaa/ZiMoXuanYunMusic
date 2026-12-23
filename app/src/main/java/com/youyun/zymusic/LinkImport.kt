package com.youyun.zymusic

import android.content.Context

object LinkImport {
    sealed class Result {
        data class Single(val track: NeteaseTrack) : Result()
        data class Playlist(val tracks: List<NeteaseTrack>, val name: String = "") : Result()
        data class Album(val album: Netease.SearchAlbum, val tracks: List<NeteaseTrack>) : Result()
        data class Artist(val artist: Netease.SearchArtist, val tracks: List<NeteaseTrack>) : Result()
        data class Failed(val message: String) : Result()
    }

    private fun hashId(raw: String): Long =
        raw.hashCode().toLong().let { if (it <= 0) -it + 1 else it }

    private fun find(text: String, pattern: String): String? =
        Regex(pattern).find(text)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }

    private fun failed(kind: String, label: String): Result =
        Result.Failed("认出了${label}${kind}链接，但没拿到歌曲（可能已下架、私密或需登录对应平台）")

    private fun single(track: NeteaseTrack?, label: String): Result =
        if (track != null && track.name.isNotBlank()) Result.Single(track)
        else failed("单曲", label)

    private fun playlist(tracks: List<NeteaseTrack>, name: String, label: String): Result =
        if (tracks.isNotEmpty()) Result.Playlist(tracks, name) else failed("歌单", label)

    private fun album(
        info: Netease.SearchAlbum?,
        tracks: List<NeteaseTrack>,
        label: String,
        source: String,
        id: Long,
        extraId: String
    ): Result {
        if (tracks.isEmpty()) return failed("专辑", label)
        val first = tracks.first()
        val resolved = info?.copy(
            name = info.name.ifBlank { first.album },
            artist = info.artist.ifBlank { first.artists },
            coverUrl = info.coverUrl.ifBlank { first.coverUrl },
            trackCount = if (info.trackCount > 0) info.trackCount else tracks.size
        ) ?: Netease.SearchAlbum(
            id = id,
            name = first.album,
            artist = first.artists,
            coverUrl = first.coverUrl,
            source = source,
            extraId = extraId,
            trackCount = tracks.size
        )
        if (resolved.name.isBlank()) return failed("专辑", label)
        return Result.Album(resolved, tracks)
    }

    private fun artist(
        info: Netease.SearchArtist?,
        tracks: List<NeteaseTrack>,
        label: String,
        source: String,
        id: Long,
        extraId: String
    ): Result {
        val first = tracks.firstOrNull()
        val resolved = info?.copy(
            avatarUrl = info.avatarUrl.ifBlank { first?.coverUrl.orEmpty() },
            musicCount = if (info.musicCount > 0) info.musicCount else tracks.size
        ) ?: first?.let {
            val name = it.artists.substringBefore(" / ").trim()
            if (name.isBlank() || name == "未知歌手") null else Netease.SearchArtist(
                id = id,
                name = name,
                avatarUrl = it.coverUrl,
                albumCount = 0,
                musicCount = tracks.size,
                source = source,
                extraId = extraId
            )
        }
        if (resolved == null || resolved.name.isBlank()) return failed("歌手", label)
        if (tracks.isEmpty() && info == null) return failed("歌手", label)
        return Result.Artist(resolved, tracks)
    }

    fun resolve(
        context: Context,
        rawText: String,
        neteaseCookie: String,
        qqCookie: String
    ): Result {
        val raw = rawText.trim()
        if (raw.isBlank()) return Result.Failed("先粘贴分享链接")
        val shortHosts = listOf(
            "t1.kugou.com", "t3.kugou.com", "t4.kugou.com", "163cn.tv", "b23.tv",
            "bili2233.cn", "acg.tv", "c.migu.cn", "qishui.douyin.com", "spotify.link",
            "spotify.app.link", "youtu.be", "apple.co", "c.y.qq.com", "v.douyin.com",
            "iesdouyin.com", "s.kuwo.cn", "t.cn"
        )
        if (shortHosts.any { raw.contains(it) }) {
            val expanded = runCatching { Netease.expandShareLink(raw) }.getOrDefault(raw)
            if (expanded != raw) {
                matchKnown(expanded, context, neteaseCookie, qqCookie)?.let { return it }
            }
        }
        matchKnown(raw, context, neteaseCookie, qqCookie)?.let { return it }
        val expanded = runCatching { Netease.expandShareLink(raw) }.getOrDefault(raw)
        if (expanded != raw) {
            matchKnown(expanded, context, neteaseCookie, qqCookie)?.let { return it }
        }
        val plainId = raw.toLongOrNull()
        if (plainId != null && plainId > 0) {
            return single(
                runCatching {
                    Netease.fetchSongDetail(plainId, neteaseCookie.ifBlank { null })
                }.getOrNull(),
                "网易云"
            )
        }
        return Result.Failed("没认出这个链接，或拿不到歌曲，换个分享链接试试")
    }

    fun tracksOf(result: Result): List<NeteaseTrack> = when (result) {
        is Result.Single -> listOf(result.track)
        is Result.Playlist -> result.tracks
        is Result.Album -> result.tracks
        is Result.Artist -> result.tracks
        is Result.Failed -> emptyList()
    }

    private fun matchKnown(
        text: String,
        context: Context,
        neteaseCookie: String,
        qqCookie: String
    ): Result? {
        val lower = text.lowercase()
        return when {
            lower.contains("music.163.com") || lower.contains("163cn.tv") ->
                netease(text, neteaseCookie)
            lower.contains("qq.com") -> qq(text, qqCookie)
            lower.contains("h5app.kuwo.cn/m/bodian") || lower.contains("bodian.kuwo.cn") ->
                bodian(text)
            lower.contains("kugou.com") -> kugou(text)
            lower.contains("kuwo.cn") -> kuwo(text)
            lower.contains("qishui") || lower.contains("music.douyin.com") -> soda(text)
            Douyin.isDouyinLink(text) -> {
                val tracks = runCatching { Douyin.fetchTracks(text) }.getOrDefault(emptyList())
                when {
                    tracks.size == 1 -> Result.Single(tracks.first())
                    tracks.isNotEmpty() -> Result.Playlist(tracks, "抖音导入")
                    else -> failed("视频", "抖音")
                }
            }
            lower.contains("migu.cn") || lower.contains("mgmusic://") -> migu(text)
            lower.contains("music.91q.com") || lower.contains("music.taihe.com") ->
                qianqian(text)
            lower.contains("huawei.com") || lower.contains("dbankcloud.cn") -> huawei(text)
            Bilibili.isBiliLink(text) -> bilibili(text)
            lower.contains("music.apple.com") || lower.contains("itunes.apple.com") ->
                apple(context, text)
            lower.contains("youtube.com") || lower.contains("youtu.be") -> youtube(text)
            lower.contains("spotify.com") || lower.contains("spotify:") ->
                spotify(context, text)
            else -> null
        }
    }

    private fun netease(text: String, cookie: String): Result {
        val label = "网易云"
        val ck = cookie.ifBlank { null }
        val albumId = find(text, """(?:#/album|/album|album)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/album/(\d+)""")?.toLongOrNull()
        val artistId = find(text, """(?:#/artist|/artist|artist)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/artist/(\d+)""")?.toLongOrNull()
        val radioId = find(text, """(?:#/djradio|/djradio|djradio)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/djradio/(\d+)""")?.toLongOrNull()
            ?: find(text, """(?:#/radio|/radio)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
        val programId = find(text, """(?:#/program|/program|program)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/program/(\d+)""")?.toLongOrNull()
        val playlistId = find(text, """(?:#/playlist|/playlist|playlist)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/playlist/(\d+)""")?.toLongOrNull()
        val songId = find(text, """(?:#/song|/song|song)\?[^#\s]*\bid=(\d+)""")?.toLongOrNull()
            ?: find(text, """163\.com/song/(\d+)""")?.toLongOrNull()
        return when {
            albumId != null && albumId > 0 -> album(
                runCatching { Netease.fetchAlbumInfo(albumId, ck) }.getOrNull(),
                runCatching { Netease.fetchAlbumTracks(albumId, ck) }.getOrDefault(emptyList()),
                label, "netease", albumId, ""
            )
            artistId != null && artistId > 0 -> {
                val detail = runCatching { Netease.fetchArtistDetail(artistId, ck) }.getOrNull()
                val info = detail?.takeIf { it.name.isNotBlank() }?.let {
                    Netease.SearchArtist(
                        id = artistId, name = it.name, avatarUrl = it.avatarUrl,
                        albumCount = it.albumCount, musicCount = it.musicCount,
                        source = "netease"
                    )
                }
                artist(
                    info,
                    runCatching { Netease.fetchArtistTopSongs(artistId, ck) }
                        .getOrDefault(emptyList()),
                    label, "netease", artistId, ""
                )
            }
            radioId != null && radioId > 0 -> playlist(
                runCatching { Netease.fetchRadioTracks(radioId, ck) }.getOrDefault(emptyList()),
                runCatching { Netease.fetchRadioInfo(radioId, ck) }.getOrNull()?.name.orEmpty()
                    .ifBlank { "网易云电台" },
                label
            )
            programId != null && programId > 0 -> single(
                runCatching { Netease.fetchRadioProgram(programId, ck) }.getOrNull(),
                label
            )
            playlistId != null && playlistId > 0 -> playlist(
                runCatching { Netease.fetchPlaylistTracks(playlistId, cookie) }
                    .getOrDefault(emptyList()),
                runCatching { Netease.fetchPlaylistInfo(playlistId, ck) }.getOrNull()?.name.orEmpty(),
                label
            )
            songId != null && songId > 0 -> single(
                runCatching { Netease.fetchSongDetail(songId, ck) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了网易云链接，但没找到歌曲/歌单/专辑/歌手/电台 ID，换个分享链接试试")
        }
    }

    private fun qq(text: String, cookie: String): Result {
        val label = "QQ音乐"
        val ck = cookie.ifBlank { null }
        val personalizedId = find(text, """personalized_playlist(?:_v2)?(?:/index\.html|\.html)?\?[^#\s]*\bid=(\d+)""")
            ?.toLongOrNull()
        val albumKey = find(text, """albumDetail/([A-Za-z0-9]{8,})""")
            ?: find(text, """[?&#](?:albummid|albumMid|album_mid)=([A-Za-z0-9]{8,})""")
            ?: find(text, """details/album\.html\?[^#\s]*\bid=([A-Za-z0-9]{8,})""")
            ?: find(text, """[?&#]albumid=(\d+)""")
        val singerKey = find(text, """(?:singerDetail|singer)/([A-Za-z0-9]{8,})""")
            ?: find(text, """[?&#](?:singermid|singerMid|singer_mid)=([A-Za-z0-9]{8,})""")
            ?: find(text, """details/singer\.html\?[^#\s]*\bid=([A-Za-z0-9]{8,})""")
            ?: find(text, """[?&#]singerid=(\d+)""")
        val dissId = find(text, """(?:disstid=|dissid=|playlist/)(\d+)""")?.toLongOrNull()
        val songMid = find(text, """(?:songDetail/|songmid=)([A-Za-z0-9]{10,})""")
            ?: find(text, """[?&#]mid=([A-Za-z0-9]{10,})""")
        return when {
            personalizedId != null && personalizedId > 0 -> playlist(
                runCatching { QqMusic.fetchPersonalizedPlaylistTracks(personalizedId, ck) }
                    .getOrDefault(emptyList()),
                "QQ个性化歌单",
                label
            )
            albumKey != null -> {
                val info = runCatching { QqMusic.fetchAlbumInfo(albumKey) }.getOrNull()
                val mid = info?.extraId?.ifBlank { albumKey } ?: albumKey
                val tracks = runCatching {
                    QqMusic.fetchAlbumTracks(mid, info?.name.orEmpty(), ck)
                }.getOrDefault(emptyList())
                album(info, tracks, label, "qq", info?.id ?: hashId(albumKey), mid)
            }
            singerKey != null -> {
                val info = runCatching { QqMusic.fetchArtistInfo(singerKey) }.getOrNull()
                val tracks = if (info == null) emptyList() else runCatching {
                    QqMusic.searchSongs(info.name, ck)
                        .filter { it.artists.contains(info.name, true) }
                        .ifEmpty { QqMusic.searchSongs(info.name, ck) }
                }.getOrDefault(emptyList())
                artist(info, tracks, label, "qq", info?.id ?: hashId(singerKey), info?.extraId ?: singerKey)
            }
            dissId != null && dissId > 0 -> playlist(
                runCatching { QqMusic.fetchPlaylistTracks(dissId, ck) }.getOrDefault(emptyList()),
                runCatching { QqMusic.fetchPlaylistInfo(dissId, ck) }.getOrNull()?.name.orEmpty(),
                label
            )
            songMid != null -> single(
                runCatching { QqMusic.fetchSongDetail(songMid) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了QQ音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun kugou(text: String): Result {
        val label = "酷狗"
        val concept = text.contains("h5.kugou.com/v2/") ||
            text.contains("appid=3116") || text.contains("concept")
        val source = if (concept) "kugou_concept" else "kugou"
        val gcid = find(text, """kugou\.com/songlist/(gcid_[A-Za-z0-9]+)""")
        val specialId = find(text, """(?:kugou\.com/yy/special/single/|kugou\.com/plist/list/|specialid=)(\d+)""")
            ?.toLongOrNull()
            ?: gcid?.let { runCatching { Platforms.kugouGcidSpecialId(it) }.getOrNull() }
        val hash = find(text, """[?&#]hash=([0-9A-Fa-f]{32})""")
        val albumId = find(text, """kugou\.com/(?:yy/)?album/(?:single/|info/)?(\d+)""")
            ?: find(text, """kugou\.com/album/info/(\d+)""")
            ?: find(text, """[?&#]album_?id=(\d+)""").takeIf { hash == null }
        val singerId = find(text, """kugou\.com/(?:yy/)?singer/(?:home/|info/)?(\d+)""")
            ?: find(text, """[?&#]singer_?id=(\d+)""")
        val albumAudioId = find(text, """[?&#]album_audio_id=(\d+)""")?.toLongOrNull() ?: 0L
        val shareAlbumId = find(text, """[?&#]album_id=(\d+)""").orEmpty()
        return when {
            specialId != null && specialId > 0 -> playlist(
                runCatching { Platforms.kugouPlaylistTracks(specialId, concept) }
                    .getOrDefault(emptyList()),
                "",
                label
            )
            hash != null -> single(
                runCatching {
                    Platforms.kugouSongByHash(hash, shareAlbumId, albumAudioId, concept)
                        ?: Platforms.kugouSongFromSharePage(urlOf(text), concept)
                }.getOrNull(),
                label
            )
            albumId != null -> album(
                runCatching { Platforms.kugouAlbumInfo(albumId, concept) }.getOrNull(),
                runCatching { Platforms.kugouAlbumTracks(albumId, concept) }
                    .getOrDefault(emptyList()),
                label, source, albumId.toLongOrNull() ?: hashId(albumId), albumId
            )
            singerId != null -> artist(
                runCatching { Platforms.kugouArtistInfo(singerId, concept) }.getOrNull(),
                runCatching { Platforms.kugouArtistTracks(singerId, concept) }
                    .getOrDefault(emptyList()),
                label, source, singerId.toLongOrNull() ?: hashId(singerId), singerId
            )
            else -> single(
                runCatching { Platforms.kugouSongFromSharePage(urlOf(text), concept) }.getOrNull(),
                label
            )
        }
    }

    private fun kuwo(text: String): Result {
        val label = "酷我"
        val albumId = find(text, """kuwo\.cn/(?:newh5app/)?album_detail/(\d+)""")
            ?: find(text, """[?&#](?:albumId|album_id|albumid)=(\d+)""")
        val artistId = find(text, """kuwo\.cn/(?:newh5app/)?(?:artist_detail|singer_detail)/(\d+)""")
            ?: find(text, """[?&#](?:artistId|artist_id|singerId)=(\d+)""")
        val pid = find(text, """kuwo\.cn/(?:newh5app/)?(?:playlist_detail|playlist|songlist)/(\d+)""")
            ?.toLongOrNull()
            ?: find(text, """[?&#](?:pid|playlistId|playlist_id)=(\d+)""")?.toLongOrNull()
        val rid = find(text, """kuwo\.cn/(?:newh5app/)?(?:play_detail|yinyue|song)/(\d+)""")
            ?: find(text, """[?&#](?:rid|musicId|musicid)=(\d+)""")
        return when {
            albumId != null -> {
                val (info, tracks) = runCatching { Platforms.kuwoAlbumDetail(albumId) }
                    .getOrDefault(null to emptyList())
                album(info, tracks, label, "kuwo", albumId.toLongOrNull() ?: hashId(albumId), albumId)
            }
            artistId != null -> {
                val (info, tracks) = runCatching { Platforms.kuwoArtistDetail(artistId) }
                    .getOrDefault(null to emptyList())
                artist(info, tracks, label, "kuwo", artistId.toLongOrNull() ?: hashId(artistId), artistId)
            }
            pid != null -> playlist(
                runCatching { Platforms.kuwoPlaylistTracks(pid) }.getOrDefault(emptyList()),
                "",
                label
            )
            rid != null -> single(
                runCatching { Platforms.kuwoSongDetail(rid) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了酷我链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun soda(text: String): Result {
        val label = "汽水音乐"
        val albumId = find(text, """share/album\?[^#\s]*album_id=(\d+)""")
            ?: find(text, """qishui\.com/album/(\d+)""")
            ?: find(text, """[?&#]album_id=(\d+)""")
        val artistId = find(text, """share/(?:artist|singer)\?[^#\s]*(?:artist_id|singer_id)=(\d+)""")
            ?: find(text, """qishui\.com/(?:artist|singer)/(\d+)""")
            ?: find(text, """[?&#](?:artist_id|singer_id)=(\d+)""")
        val playlistId = find(text, """share/playlist\?[^#\s]*playlist_id=(\d+)""")
            ?: find(text, """qishui\.com/playlist/(\d+)""")
        val trackId = find(text, """share/track\?[^#\s]*track_id=(\d+)""")
            ?: find(text, """douyin\.com/qishui/song/(\d+)""")
            ?: find(text, """qishui\.com/(?:song|track)/(\d+)""")
        return when {
            albumId != null -> {
                val (info, tracks) = runCatching { Platforms.sodaAlbumDetail(albumId) }
                    .getOrDefault(null to emptyList())
                album(info, tracks, label, "soda", albumId.toLongOrNull() ?: hashId(albumId), albumId)
            }
            artistId != null -> {
                val (info, tracks) = runCatching { Platforms.sodaArtistDetail(artistId) }
                    .getOrDefault(null to emptyList())
                artist(info, tracks, label, "soda", artistId.toLongOrNull() ?: hashId(artistId), artistId)
            }
            playlistId != null -> playlist(
                runCatching { Platforms.sodaPlaylistTracks(playlistId) }.getOrDefault(emptyList()),
                "",
                label
            )
            trackId != null -> single(
                runCatching { Platforms.sodaSongDetail(trackId) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了汽水音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun bodian(text: String): Result {
        val label = "波点音乐"
        val albumId = find(text, """album(?:\.html)?\?[^#\s]*albumId=(\d+)""")
            ?: find(text, """[?&#]albumId=(\d+)""")
        val artistId = find(text, """(?:artist|singer)(?:\.html)?\?[^#\s]*(?:artistId|singerId)=(\d+)""")
            ?: find(text, """[?&#](?:artistId|singerId)=(\d+)""")
        val playlistId = find(text, """collection\.html\?[^#\s]*playlistId=(\d+)""")?.toLongOrNull()
        val source = find(text, """collection\.html\?[^#\s]*source=(\d+)""") ?: "4"
        val musicId = find(text, """playMusic\.html\?[^#\s]*musicId=(\d+)""")?.toLongOrNull()
            ?: find(text, """[?&#]musicId=(\d+)""")?.toLongOrNull()
        return when {
            albumId != null -> album(
                null,
                runCatching { Bodian.albumTracks(albumId) }.getOrDefault(emptyList()),
                label, "bodian", albumId.toLongOrNull() ?: hashId(albumId), albumId
            )
            artistId != null -> artist(
                null,
                runCatching { Bodian.artistTracks(artistId) }.getOrDefault(emptyList()),
                label, "bodian", artistId.toLongOrNull() ?: hashId(artistId), artistId
            )
            playlistId != null -> playlist(
                runCatching { Bodian.playlistTracks(playlistId, source) }.getOrDefault(emptyList()),
                "",
                label
            )
            musicId != null -> single(
                runCatching { Bodian.songDetail(musicId) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了波点音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun migu(text: String): Result {
        val label = "咪咕音乐"
        val albumId = find(text, """music\.migu\.cn/v5/#/album\?[^#\s]*\bid=(\d+)""")
            ?: find(text, """music\.migu\.cn/v3/music/album/(\d+)""")
            ?: find(text, """share/album/index\.html\?[^#\s]*\bid=(\d+)""")
            ?: find(text, """[?&#]albumId=(\d+)""")
        val singerId = find(text, """music\.migu\.cn/v5/#/(?:singer|artist)\?[^#\s]*\bid=(\d+)""")
            ?: find(text, """music\.migu\.cn/v3/music/(?:singer|artist)/(\d+)""")
            ?: find(text, """share/(?:singer|artist)/index\.html\?[^#\s]*\bid=(\d+)""")
            ?: find(text, """[?&#](?:singerId|artistId)=(\d+)""")
        val playlistId = find(text, """music\.migu\.cn/v5/#/playlist\?[^#\s]*playlistId=(\d+)""")
            ?.toLongOrNull()
            ?: find(text, """music\.migu\.cn/v3/music/playlist/(\d+)""")?.toLongOrNull()
            ?: find(text, """song-list-info\?id=(\d+)""")?.toLongOrNull()
        val contentId = find(text, """h5\.nf\.migu\.cn/app/v[34]/p/share/song/index\.html\?[^#\s]*\bid=(\d{15,})""")
            ?: find(text, """music\.migu\.cn/v5/#/song\?[^#\s]*\bid=(\d{15,})""")
        return when {
            albumId != null -> album(
                null,
                runCatching { Migu.albumTracks(albumId) }.getOrDefault(emptyList()),
                label, "migu", albumId.toLongOrNull() ?: hashId(albumId), albumId
            )
            singerId != null -> artist(
                null,
                runCatching { Migu.artistTracks(singerId) }.getOrDefault(emptyList()),
                label, "migu", singerId.toLongOrNull() ?: hashId(singerId), singerId
            )
            playlistId != null -> playlist(
                runCatching { Migu.playlistTracks(playlistId) }.getOrDefault(emptyList()),
                "",
                label
            )
            contentId != null -> single(
                runCatching { Migu.songDetailByContentId(contentId) }.getOrNull(),
                label
            )
            else -> Result.Failed("认出了咪咕音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun qianqian(text: String): Result {
        val label = "千千音乐"
        val host = """(?:music\.91q\.com|music\.taihe\.com)"""
        val playlistId = find(text, """$host/songlist/(\d+)""")?.toLongOrNull()
            ?: find(text, """[?&#](?:songlistId|playlistId)=(\d+)""")?.toLongOrNull()
        val tsid = find(text, """$host/song/(T\d+)""")
            ?: find(text, """[?&#](?:TSID|tsid)=(T\d+)""")
        val albumCode = find(text, """$host/album/(P\d+)""")
            ?: find(text, """[?&#](?:albumAssetCode|albumCode)=(P\d+)""")
        val artistCode = find(text, """$host/artist/(A\d+)""")
            ?: find(text, """[?&#]artistCode=(A\d+)""")
        return when {
            playlistId != null -> playlist(
                runCatching { Qianqian.playlistTracks(playlistId) }.getOrDefault(emptyList()),
                "",
                label
            )
            tsid != null -> single(
                runCatching { Qianqian.songDetail(tsid) }.getOrNull(),
                label
            )
            albumCode != null -> album(
                runCatching { Qianqian.albumInfo(albumCode) }.getOrNull(),
                runCatching { Qianqian.albumTracks(albumCode) }.getOrDefault(emptyList()),
                label, "qianqian", hashId(albumCode), albumCode
            )
            artistCode != null -> artist(
                runCatching { Qianqian.artistInfo(artistCode) }.getOrNull(),
                runCatching { Qianqian.artistTracks(artistCode) }.getOrDefault(emptyList()),
                label, "qianqian", hashId(artistCode), artistCode
            )
            else -> Result.Failed("认出了千千音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun huawei(text: String): Result {
        val label = "华为音乐"
        fun typed(kind: String): String? =
            find(text, """(?:#/|/)$kind(?:/|\?[^#\s]*\b(?:id|contentId|contentID)=)([A-Za-z0-9_-]+)""")
                ?: find(text, """[?&#]${kind}Id=([A-Za-z0-9_-]+)""")
                ?: find(text, """[?&#]${kind}ID=([A-Za-z0-9_-]+)""")
        val typeParam = find(text, """[?&#](?:contentType|type)=(\d)""")
        val contentId = find(text, """[?&#](?:contentId|contentID|contentCode)=([A-Za-z0-9_-]+)""")
        val songId = typed("song") ?: typed("music")
            ?: contentId.takeIf { typeParam == "1" }
        val albumId = typed("album") ?: contentId.takeIf { typeParam == "2" }
        val artistId = typed("artist") ?: typed("singer")
            ?: contentId.takeIf { typeParam == "3" }
        val playlistId = typed("playlist") ?: typed("musiclist") ?: typed("musicList")
            ?: contentId.takeIf { typeParam == "4" || typeParam == "5" }
        return when {
            songId != null -> single(
                runCatching { Huawei.songDetail(songId) }.getOrNull(),
                label
            )
            albumId != null -> album(
                runCatching { Huawei.albumInfo(albumId) }.getOrNull(),
                runCatching { Huawei.albumTracks(albumId) }.getOrDefault(emptyList()),
                label, "huawei", hashId(albumId), albumId
            )
            artistId != null -> artist(
                runCatching { Huawei.artistInfo(artistId) }.getOrNull(),
                runCatching { Huawei.artistTracks(artistId) }.getOrDefault(emptyList()),
                label, "huawei", hashId(artistId), artistId
            )
            playlistId != null -> {
                val tracks = runCatching { Huawei.playlistTracks("playlist:$playlistId") }
                    .getOrDefault(emptyList())
                    .ifEmpty {
                        runCatching { Huawei.playlistTracks("owned:$playlistId") }
                            .getOrDefault(emptyList())
                    }
                playlist(
                    tracks,
                    runCatching { Huawei.playlistInfo(playlistId) }.getOrNull()?.name.orEmpty(),
                    label
                )
            }
            else -> Result.Failed("认出了华为音乐链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun bilibili(text: String): Result {
        val label = "哔哩哔哩"
        val audioId = find(text, """bilibili\.com/audio/au(\d+)""")
            ?: find(text, """[?&#]au=(\d+)""")
        val menuId = find(text, """bilibili\.com/audio/am(\d+)""")
        val favId = find(text, """[?&#]fid=(\d+)""")?.toLongOrNull()
            ?: find(text, """bilibili\.com/(?:medialist/detail/|list/)ml(\d+)""")?.toLongOrNull()
            ?: find(text, """[?&#]media_id=(\d+)""")?.toLongOrNull()
        val seasonMid = find(text, """space\.bilibili\.com/(\d+)""")
        val seasonId = find(text, """(?:collectiondetail|seriesdetail|season)[^#\s]*[?&#](?:sid|season_id|series_id)=(\d+)""")
            ?: find(text, """[?&#](?:season_id|series_id)=(\d+)""")
        return when {
            audioId != null -> single(
                runCatching { Bilibili.audioTrack(audioId) }.getOrNull(),
                label
            )
            menuId != null -> {
                val (info, tracks) = runCatching { Bilibili.audioMenuTracks(menuId) }
                    .getOrDefault(null to emptyList())
                playlist(tracks, info?.name.orEmpty().ifBlank { "哔哩哔哩音频歌单" }, label)
            }
            seasonId != null && seasonMid != null -> playlist(
                runCatching { Bilibili.hubTracks("hub:season:$seasonMid:$seasonId") }
                    .getOrDefault(emptyList()),
                runCatching { Bilibili.seasonInfo(seasonMid, seasonId) }.getOrNull()?.name.orEmpty()
                    .ifBlank { "哔哩哔哩合集" },
                label
            )
            favId != null && favId > 0 -> playlist(
                runCatching { Bilibili.fetchFavTracks(favId) }.getOrDefault(emptyList()),
                runCatching { Bilibili.fetchFavInfo(favId) }.getOrNull()?.name.orEmpty()
                    .ifBlank { "哔哩哔哩收藏夹" },
                label
            )
            else -> {
                val tracks = runCatching { Bilibili.fetchTracks(text) }.getOrDefault(emptyList())
                when {
                    tracks.size == 1 -> Result.Single(tracks.first())
                    tracks.isNotEmpty() -> Result.Playlist(tracks, tracks.first().name)
                    else -> failed("视频", label)
                }
            }
        }
    }

    private fun apple(context: Context, text: String): Result {
        val label = "Apple Music"
        val libraryPlaylistId = find(text, """apple\.com/(?:[a-z]{2}/)?library/playlist/(?:[^/?#]+/)?(p\.[A-Za-z0-9_-]+)""")
            ?: find(text, """apple\.com/(?:[a-z]{2}/)?playlist/(?:[^/?#]+/)?(p\.[A-Za-z0-9_-]+)""")
        val songId = find(text, """apple\.com/[^?#\s]*[?&]i=(\d+)""")
            ?: find(text, """apple\.com/(?:[a-z]{2}/)?song/(?:[^/?#]+/)?(\d+)""")
        val playlistId = find(
            text,
            """apple\.com/(?:[a-z]{2}/)?playlist/(?:[^/?#]+/)?(?:id)?(pl\.(?:u-)?[A-Za-z0-9_-]+)"""
        )
        val albumId = find(text, """apple\.com/(?:[a-z]{2}/)?album/(?:[^/?#]+/)?(?:id)?(\d+)""")
        val artistId = find(text, """apple\.com/(?:[a-z]{2}/)?artist/(?:[^/?#]+/)?(\d+)""")
        return when {
            libraryPlaylistId != null -> {
                val tracks = runCatching {
                    AppleMusic.playlistTracks(context, libraryPlaylistId)
                }.getOrDefault(emptyList())
                if (tracks.isEmpty() && !AppleMusic.loggedIn()) {
                    Result.Failed("这是 Apple Music 资料库歌单，先在设置-音源登录 Apple Music 后再导入")
                } else {
                    playlist(
                        tracks,
                        runCatching { AppleMusic.playlistInfo(context, libraryPlaylistId) }
                            .getOrNull()?.name.orEmpty(),
                        label
                    )
                }
            }
            songId != null -> single(
                runCatching { AppleMusic.songById(context, songId) }.getOrNull(),
                label
            )
            playlistId != null -> {
                val tracks = runCatching {
                    AppleMusic.playlistTracks(context, "catalog:$playlistId")
                }.getOrDefault(emptyList()).ifEmpty {
                    runCatching { AppleMusic.playlistTracks(context, playlistId) }
                        .getOrDefault(emptyList())
                }
                playlist(
                    tracks,
                    runCatching { AppleMusic.playlistInfo(context, "catalog:$playlistId") }
                        .getOrNull()?.name.orEmpty(),
                    label
                )
            }
            albumId != null -> album(
                runCatching { AppleMusic.albumInfo(context, albumId) }.getOrNull(),
                runCatching { AppleMusic.albumTracks(context, albumId) }.getOrDefault(emptyList()),
                label, "apple", albumId.toLongOrNull() ?: hashId(albumId), albumId
            )
            artistId != null -> artist(
                runCatching { AppleMusic.artistInfo(context, artistId) }.getOrNull(),
                runCatching { AppleMusic.artistTopSongs(context, artistId) }
                    .getOrDefault(emptyList()),
                label, "apple", artistId.toLongOrNull() ?: hashId(artistId), artistId
            )
            else -> Result.Failed("认出了 Apple Music 链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
        }
    }

    private fun youtube(text: String): Result {
        val label = "YouTube Music"
        val videoId = find(
            text,
            """(?:youtube\.com/(?:watch\?[^#\s]*\bv=|shorts/|embed/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})"""
        )
        val listId = find(text, """[?&]list=([A-Za-z0-9_-]+)""")
        val browseId = find(text, """music\.youtube\.com/browse/(MPREb_[A-Za-z0-9_-]+)""")
        val channelId = find(text, """music\.youtube\.com/channel/(UC[A-Za-z0-9_-]{22})""")
        val isPlaylistPage = text.contains("/playlist") && listId != null
        return when {
            isPlaylistPage && listId !in listOf("LL", "LM") -> {
                val result = runCatching { YouTubeMusic.playlistTracks(listId!!) }
                val tracks = result.getOrDefault(emptyList())
                when {
                    tracks.isNotEmpty() -> Result.Playlist(tracks, "YouTube 歌单")
                    result.exceptionOrNull() != null -> Result.Failed(
                        "YouTube 歌单导入失败：" + (result.exceptionOrNull()?.message ?: "请求被拒") +
                            "。已试登录、匿名、网页版和歌单页四条路线，请检查网络或 VPN 地区后重试"
                    )
                    else -> Result.Failed(
                        "认出了 YouTube 歌单链接，但四条路线都没拿到歌曲（可能私密、已删除或当前地区不可用）"
                    )
                }
            }
            videoId != null -> single(
                runCatching { YouTubeMusic.fetchSong(videoId) }.getOrNull(),
                label
            )
            browseId != null -> {
                val tracks = runCatching { YouTubeMusic.browseTracks(browseId) }
                    .getOrDefault(emptyList())
                album(null, tracks, label, "youtube", hashId(browseId), browseId)
            }
            channelId != null -> {
                val tracks = runCatching { YouTubeMusic.browseTracks(channelId) }
                    .getOrDefault(emptyList())
                artist(null, tracks, label, "youtube", hashId(channelId), channelId)
            }
            listId != null && listId !in listOf("LL", "LM") -> {
                val result = runCatching { YouTubeMusic.playlistTracks(listId) }
                val tracks = result.getOrDefault(emptyList())
                when {
                    tracks.isNotEmpty() -> Result.Playlist(tracks, "YouTube 歌单")
                    result.exceptionOrNull() != null -> Result.Failed(
                        "YouTube 歌单导入失败：" + (result.exceptionOrNull()?.message ?: "请求被拒") +
                            "。已试登录、匿名、网页版和歌单页四条路线，请检查网络或 VPN 地区后重试"
                    )
                    else -> Result.Failed(
                        "认出了 YouTube 歌单链接，但四条路线都没拿到歌曲（可能私密、已删除或当前地区不可用）"
                    )
                }
            }
            else -> Result.Failed("认出了 YouTube 链接，但没找到视频/歌单 ID，换个分享链接试试")
        }
    }

    private fun spotify(context: Context, text: String): Result {
        val label = "Spotify"
        val m = Regex(
            """spotify\.com/(?:intl-[a-z]{2}(?:-[a-z]{2})?/)?(?:embed/)?(track|album|playlist|artist)/([A-Za-z0-9]{22})"""
        ).find(text) ?: Regex("""spotify:(track|album|playlist|artist):([A-Za-z0-9]{22})""").find(text)
        val userPlaylist = find(text, """spotify\.com/user/[^/?#]+/playlist/([A-Za-z0-9]{22})""")
        return when {
            userPlaylist != null -> playlist(
                runCatching { Spotify.playlistTracks(context, userPlaylist) }
                    .getOrDefault(emptyList()),
                "",
                label
            )
            m == null -> Result.Failed("认出了 Spotify 链接，但没找到歌曲/歌单/专辑/歌手 ID，换个分享链接试试")
            m.groupValues[1] == "track" -> single(
                runCatching { Spotify.trackById(context, m.groupValues[2]) }.getOrNull(),
                label
            )
            m.groupValues[1] == "album" -> album(
                null,
                runCatching { Spotify.albumTracks(context, m.groupValues[2]) }
                    .getOrDefault(emptyList()),
                label, "spotify", hashId(m.groupValues[2]), m.groupValues[2]
            )
            m.groupValues[1] == "playlist" -> playlist(
                runCatching { Spotify.playlistTracks(context, m.groupValues[2]) }
                    .getOrDefault(emptyList()),
                "",
                label
            )
            else -> artist(
                null,
                runCatching { Spotify.artistTopSongs(context, m.groupValues[2]) }
                    .getOrDefault(emptyList()),
                label, "spotify", hashId(m.groupValues[2]), m.groupValues[2]
            )
        }
    }

    private fun urlOf(text: String): String =
        Regex("""https?://[^\s，。；、）)】"']+""").find(text)?.value ?: text
}
