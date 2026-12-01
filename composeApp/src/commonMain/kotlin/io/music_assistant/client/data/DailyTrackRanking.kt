package io.music_assistant.client.data

import io.music_assistant.client.data.DailyRecommendationsState.Basis
import io.music_assistant.client.data.model.server.ServerMediaItem

internal data class DailyTrackRanking(val rows: List<ServerMediaItem>, val basis: Basis)

internal fun rankDailyTracks(
    history: List<ServerMediaItem>?,
    library: List<ServerMediaItem>,
    day: Long,
    accountSeed: Int,
    limit: Int = 20,
): DailyTrackRanking {
    val played = history.orEmpty().filter { it.mediaType == "track" && safeIdentity(it.provider, it.itemId) }
    val recent = played.distinctBy { it.recordingKey() ?: it.identity() }.take(100)
    val playedIds = played.flatMap { it.identities() }.toSet()
    val playedRecordings = played.mapNotNull { it.recordingKey() }.toSet()
    val artists = mutableMapOf<String, Int>()
    val genres = mutableMapOf<String, Int>()
    recent.forEachIndexed { index, row ->
        val weight = when (index) { in 0..9 -> 3; in 10..29 -> 2; else -> 1 }
        row.artistKeys().forEach { artists[it] = (artists[it] ?: 0) + weight }
        row.genreKeys().forEach { genres[it] = (genres[it] ?: 0) + weight }
    }

    val candidates = library.asSequence().filter {
        it.mediaType == "track" && it.available != false && it.isPlayable != false &&
            safeIdentity(it.provider, it.itemId)
    }.filterNot { row -> row.identities().any { it in playedIds } || row.recordingKey()?.let { it in playedRecordings } == true }
        .map { row ->
            val artist = row.artistKeys().maxOfOrNull { artists[it] ?: 0 } ?: 0
            val genre = row.genreKeys().maxOfOrNull { genres[it] ?: 0 } ?: 0
            val relevance = 6 * artist.coerceAtMost(6) + 2 * genre.coerceAtMost(5)
            RankedTrack(row, relevance, dailyNoise(row.identity(), day, accountSeed))
        }.sortedWith(compareByDescending<RankedTrack> { it.relevance + it.noise % 16 }
            .thenByDescending { it.noise }.thenBy { it.row.identity() }).toList()
    val seenIds = mutableSetOf<String>()
    val seenRecordings = mutableSetOf<String>()
    val artistCounts = mutableMapOf<String, Int>()
    var hasPersonalPick = false
    val picks = buildList {
        // Diversify first; lift the cap if the library has few distinct artists.
        for (cap in listOf(3, Int.MAX_VALUE)) {
            for ((row, relevance) in candidates) {
                if (size >= limit) break
                val artist = row.artistKeys().firstOrNull()
                if (artist != null && (artistCounts[artist] ?: 0) >= cap) continue
                val keys = row.identities()
                val recording = row.recordingKey()
                if (keys.any { it in seenIds } || (recording != null && recording in seenRecordings)) continue
                seenIds.addAll(keys)
                recording?.let { seenRecordings.add(it) }
                artist?.let { artistCounts[it] = (artistCounts[it] ?: 0) + 1 }
                hasPersonalPick = hasPersonalPick || relevance > 0
                add(row)
            }
        }
    }
    return DailyTrackRanking(picks, when {
        history == null -> Basis.HISTORY_UNAVAILABLE
        recent.isEmpty() -> Basis.NO_HISTORY
        hasPersonalPick -> Basis.PERSONAL
        else -> Basis.NO_MATCH
    })
}

private data class RankedTrack(val row: ServerMediaItem, val relevance: Int, val noise: Int)
private fun ServerMediaItem.identity() = "$provider:$itemId"
private fun ServerMediaItem.identities() = listOf(identity()) + providerMappings.orEmpty().flatMap {
    listOf("${it.providerInstance}:${it.itemId}", "${it.providerDomain}:${it.itemId}")
}
private fun ServerMediaItem.artistKeys() = artists.orEmpty().map { it.name.key() }.filter { it.isNotEmpty() }.distinct()
private fun ServerMediaItem.genreKeys() = metadata?.genres.orEmpty().map { it.key() }.filter { it.isNotEmpty() }.distinct()
private fun ServerMediaItem.recordingKey(): String? = artistKeys().sorted().takeIf { it.isNotEmpty() }?.let {
    "${it.joinToString("\u0000")}\u0001${name.key()}"
}
private val whitespace = Regex("\\s+")
private fun String.key() = trim().lowercase().replace(whitespace, " ")

private fun dailyNoise(identity: String, day: Long, accountSeed: Int): Int {
    var x = (identity.hashCode().toLong() shl 32) xor accountSeed.toLong() xor (day * -7046029254386353131L)
    x = (x xor (x ushr 30)) * -4658895280553007687L
    x = (x xor (x ushr 27)) * -7723592293110705685L
    return ((x xor (x ushr 31)) ushr 33).toInt()
}
