package io.music_assistant.client.utils

/** Server schema that introduced localization of API response strings. */
const val SERVER_LOCALIZATION_SCHEMA = 32

/**
 * Return the locale to send during authentication, or null for servers that predate localization.
 * Unknown schemas intentionally retain the legacy payload for compatibility.
 */
fun serverLocalizationLocale(schemaVersion: Int?, locale: String): String? =
    locale.takeIf {
        it.isNotBlank() && schemaVersion != null && schemaVersion >= SERVER_LOCALIZATION_SCHEMA
    }?.let(::serverLocaleTag)

/**
 * The server names its translation bundles `zh_CN`, `zh_TW`, `en`, … while Apple hands the app
 * `zh-Hans-CN` / `zh-Hant-TW`. The server only normalises `-` to `_` and keeps the base subtag,
 * so `zh-Hans-CN` never matches a bundle and every server-side translation silently falls back to
 * English. Send the bundle's own tag instead.
 */
internal fun serverLocaleTag(locale: String): String {
    val parts = locale.split('-', '_').filter { it.isNotBlank() }
    val language = parts.firstOrNull()?.lowercase().orEmpty()
    if (language.isEmpty()) return locale
    val subtags = parts.drop(1).map { it.lowercase() }
    if (language == "zh") {
        val traditional = subtags.any { it == "hant" || it == "tw" || it == "hk" || it == "mo" }
        return if (traditional) "zh_TW" else "zh_CN"
    }
    val region = subtags.firstOrNull { it.length == 2 } ?: return language
    return language + "_" + region.uppercase()
}
