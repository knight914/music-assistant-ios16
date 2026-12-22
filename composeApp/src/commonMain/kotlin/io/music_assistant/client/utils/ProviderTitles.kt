package io.music_assistant.client.utils

/**
 * Chinese titles for provider/server-owned names (B117 port).
 *
 * The discover rows and the playlists inside them are named by whichever provider produced them:
 * OpenSubsonic, bilibili, qqmusic, netease and the LX plugin all answer in English, and the server
 * has no translation layer for them. This file is that layer, and it is deliberately narrow:
 *
 *  - only for a Chinese locale,
 *  - only for identities the client reserves itself (the folder ids the recommendations endpoint
 *    documents) or for provider-reserved dynamic ids that carry a version suffix,
 *  - never for a song, an artist, an album or a user-authored playlist, even when the text happens
 *    to match a known title.
 */
internal fun localizedProviderTitle(
    name: String,
    mediaType: String,
    locale: String,
    provider: String = "",
    itemId: String = "",
): String {
    if (!locale.startsWith("zh", ignoreCase = true)) return name
    val domain = provider.substringBefore("--")
    providerFolderTitles[Triple(domain, itemId, name)]?.let { return it }
    return when {
        // Netease dynamic entries re-issue the same name under a versioned item id.
        domain == "neteasecloudmusic" && mediaType == "folder" &&
            itemId == "recommended_radios" && name == "Personal Radio" -> "私人电台"
        domain == "neteasecloudmusic" && mediaType == "playlist" &&
            itemId == "personal_fm_dynamic" && name == "Personal FM" -> "私人 FM"
        domain == "neteasecloudmusic" && mediaType == "playlist" &&
            (itemId == "heart_mode_dynamic" || HEART_MODE_VERSIONED.matches(itemId)) &&
            name == "Heart Mode" -> "心动模式"
        domain == "lxmusic" && name == "LX Radio" &&
            ((mediaType == "folder" && itemId == "recommended_radios") ||
                (mediaType == "playlist" && itemId == "list:fm:radio")) -> "LX 电台"
        mediaType == "folder" && name == "Recommended new tracks" &&
            ((domain == "qqmusic" && itemId == "new_songs") ||
                (domain == "neteasecloudmusic" && itemId == "recommended_new_songs")) -> "推荐新歌"
        else -> name
    }
}

/**
 * Row subtitles are provider prose ("Randomly samples multiple charts, switches to a new batch
 * every 6 hours"). Only the provider-owned rows are rewritten, and only when the sentence is one
 * of the known ones — an unrecognised description is left as the server sent it.
 */
internal fun localizedProviderSubtitle(
    subtitle: String?,
    provider: String,
    itemId: String,
    locale: String,
): String? {
    if (subtitle.isNullOrBlank()) return subtitle
    if (!locale.startsWith("zh", ignoreCase = true)) return subtitle
    providerSubtitlePrefixes.firstOrNull { (prefix, _) -> subtitle.startsWith(prefix) }?.let { return it.second }
    providerFolderSubtitles[Triple(provider.substringBefore("--"), itemId, subtitle)]?.let { return it }
    return subtitle
}

private val HEART_MODE_VERSIONED = Regex("heart_mode_dynamic:[0-9]+:[0-9]+")

/** Exact reserved folder identities observed in recommendations responses. */
private val providerFolderTitles = mapOf(
    Triple("qqmusic", "guess_recommend", "Recommended tracks") to "推荐歌曲",
    Triple("neteasecloudmusic", "daily_songs", "Recommended tracks") to "推荐歌曲",
    Triple("qqmusic", "recommended_playlists", "Recommended playlists") to "推荐歌单",
    Triple("neteasecloudmusic", "recommended_playlists", "Recommended playlists") to "推荐歌单",
    Triple("lxmusic", "recommended_playlists", "Playlist Picks") to "精选歌单",
    Triple("lxmusic", "daily_songs", "Daily Picks") to "每日推荐",
    Triple("lxmusic", "recommended_new_songs", "New Song Picks") to "新歌精选",
    Triple("bilibili", "rank_music", "Music chart") to "音乐排行榜",
    Triple("bilibili", "new_music", "New releases") to "最新发行",
    Triple("bilibili", "region_music", "Regional chart") to "分区排行榜",
    Triple("opensubsonic", "subsonic_newest_podcasts", "Newest Podcast Episodes") to "最新播客单集",
    Triple("opensubsonic", "subsonic_starred_albums", "Starred Items") to "已收藏项目",
    Triple("opensubsonic", "subsonic_new_albums", "Recently added albums") to "最近添加的专辑",
    Triple("opensubsonic", "subsonic_most_played", "Most Played Albums") to "最常播放的专辑",
    Triple("recommendations", "in_progress", "In progress") to "继续播放",
    Triple("recommendations", "recently_played", "Recently played") to "最近播放",
    Triple("recommendations", "recently_added_tracks", "Recently added tracks") to "最近添加的歌曲",
    Triple("recommendations", "recently_added_albums", "Recently added albums") to "最近添加的专辑",
    Triple("recommendations", "random_artists", "Random artists") to "随机艺人",
    Triple("recommendations", "random_albums", "Random albums") to "随机专辑",
    Triple("recommendations", "recent_favorite_tracks", "Recently favorited tracks") to "最近收藏的歌曲",
    Triple("recommendations", "favorite_playlists", "Favorite playlists") to "收藏的歌单",
    Triple("recommendations", "favorite_radio", "Favorite Radio stations") to "收藏的电台",
    Triple("recommendations", "recent_artists", "Recent artists") to "最近聆听的艺人",
    Triple("recommendations", "recent_tracks", "Recent tracks") to "最近聆听的歌曲",
    Triple("recommendations", "forgotten_tracks", "Forgotten Tracks") to "被遗忘的歌曲",
    Triple("recommendations", "forgotten_albums", "Forgotten Albums") to "被遗忘的专辑",
    Triple("recommendations", "forgotten_artists", "Forgotten Artists") to "被遗忘的艺人",
    Triple("recommendations", "most_played_tracks", "Most Played Tracks") to "最常播放的歌曲",
    Triple("recommendations", "never_played_tracks", "Never / Rarely Played") to "从未或很少播放",
    Triple("recommendations", "random_tracks", "Random tracks") to "随机歌曲",
    Triple("recommendations", "random_playlists", "Random playlists") to "随机歌单",
    Triple("recommendations", "new_albums", "New albums") to "新专辑",
)

/** Provider prose that has a fixed client-side wording. Prefix match, longest first. */
private val providerSubtitlePrefixes = listOf(
    "Randomly samples multiple charts, switches to a new batch every" to
        "随机抽取多个榜单，定期换一批",
    "Randomly samples multiple charts" to "随机抽取多个榜单",
    "Songs you haven't played in a while" to "很久没听的歌曲",
    "Tracks you have never played" to "从未播放过的歌曲",
)

private val providerFolderSubtitles = mapOf(
    Triple("lxmusic", "list:fm:radio", "Randomly samples multiple charts, switches to a new batch every 6 hours") to
        "随机抽取多个榜单，每 6 小时换一批",
)
