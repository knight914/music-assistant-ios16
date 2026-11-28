package io.music_assistant.client.utils

/** Never translate songs, artists or user-authored names just because the text matches. */
internal fun localizedProviderTitle(
    name: String,
    mediaType: String,
    translationKey: String?,
    locale: String,
): String {
    if (!locale.startsWith("zh", ignoreCase = true) || translationKey.isNullOrBlank()) return name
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
