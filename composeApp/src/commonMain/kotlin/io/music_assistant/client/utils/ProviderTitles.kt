package io.music_assistant.client.utils

/** Never translate songs, artists or user-authored names just because the text matches. */
internal fun localizedProviderTitle(
    name: String,
    mediaType: String,
    translationKey: String?,
    locale: String,
    provider: String = "",
    itemId: String = "",
): String {
    if (!locale.startsWith("zh", ignoreCase = true)) return name
    // Older servers strip translation_key. Match only provider-owned reserved IDs and types;
    // never infer a translation from a song title or an ordinary user playlist name.
    val domain = provider.substringBefore("--")
    val systemTitle = when {
        domain == "neteasecloudmusic" && mediaType == "folder" && itemId == "recommended_radios" && name == "Personal Radio" -> "私人电台"
        domain == "neteasecloudmusic" && mediaType == "playlist" && itemId == "personal_fm_dynamic" && name == "Personal FM" -> "私人 FM"
        domain == "neteasecloudmusic" && mediaType == "playlist" &&
            (itemId == "heart_mode_dynamic" || Regex("heart_mode_dynamic:[0-9]+:[0-9]+").matches(itemId)) && name == "Heart Mode" -> "心动模式"
        domain == "lxmusic" && name == "LX Radio" &&
            ((mediaType == "folder" && itemId == "recommended_radios") ||
                (mediaType == "playlist" && itemId == "list:fm:radio")) -> "LX 电台"
        mediaType == "folder" && name == "Recommended new tracks" &&
            ((domain == "qqmusic" && itemId == "new_songs") ||
                (domain == "neteasecloudmusic" && itemId == "recommended_new_songs")) -> "推荐新歌"
        else -> null
    }
    if (systemTitle != null) return systemTitle
    if (translationKey.isNullOrBlank()) return name
    if (mediaType !in setOf("folder", "playlist", "radio")) return name
    return when (translationKey to name) {
        "personal_radio" to "Personal Radio" -> "私人电台"
        "personal_fm" to "Personal FM" -> "私人 FM"
        "heart_mode" to "Heart Mode" -> "心动模式"
        "recommended_new_tracks" to "Recommended new tracks" -> "推荐新歌"
        "radio" to "LX Radio" -> "LX 电台"
        else -> name
    }
}

internal fun defaultPhoneName(locale: String): String =
    if (locale.startsWith("zh", ignoreCase = true)) "我的手机" else "My Phone"
