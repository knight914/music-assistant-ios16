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
    return when (name) {
        "Personal Radio" -> "私人电台"
        "Personal FM" -> "私人 FM"
        "Heart Mode" -> "心动模式"
        "Recommended new tracks" -> "推荐新歌"
        else -> name
    }
}

internal fun defaultPhoneName(locale: String): String =
    if (locale.startsWith("zh", ignoreCase = true)) "我的手机" else "My Phone"
