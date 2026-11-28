package io.music_assistant.client.data

import com.russhwolf.settings.Settings
import io.music_assistant.client.data.model.client.items.Track
import io.music_assistant.client.utils.myJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** References only: no stream URLs, tokens, provider writes or offline audio. */
@Serializable
data class LocalFavoriteTrack(val provider: String, val itemId: String, val name: String, val artist: String) {
    val uri: String get() = "$provider://track/$itemId"
}

class LocalTrackFavorites(private val settings: Settings) {
    private val key = "local_track_favorites_v1"
    private val mutable = MutableStateFlow(read())
    val tracks = mutable.asStateFlow()
    private fun read(): List<LocalFavoriteTrack> = runCatching {
        myJson.decodeFromString<List<LocalFavoriteTrack>>(settings.getString(key, "[]"))
            .filter { safeIdentity(it.provider, it.itemId) }
    }.getOrDefault(emptyList())

    fun contains(track: Track): Boolean = tracks.value.any { it.provider == track.provider && it.itemId == track.itemId }
    fun toggle(track: Track) {
        if (contains(track)) remove(track.provider, track.itemId)
        else if (safeIdentity(track.provider, track.itemId)) {
            save(tracks.value + LocalFavoriteTrack(track.provider, track.itemId, track.name, track.subtitle))
        }
    }
    fun remove(provider: String, itemId: String) = save(tracks.value.filterNot { it.provider == provider && it.itemId == itemId })
    private fun save(value: List<LocalFavoriteTrack>) {
        settings.putString(key, myJson.encodeToString(value))
        mutable.value = value
    }
    companion object {
        fun safeIdentity(provider: String, itemId: String): Boolean =
            Regex("[A-Za-z0-9_-]+").matches(provider) && itemId.isNotBlank() &&
                !itemId.contains("://") && !itemId.contains('?') && !itemId.contains('#')
    }
}
