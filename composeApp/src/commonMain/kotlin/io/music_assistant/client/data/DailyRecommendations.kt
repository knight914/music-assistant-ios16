package io.music_assistant.client.data

import io.music_assistant.client.api.Request
import io.music_assistant.client.api.ServiceClient
import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.data.model.client.items.Track
import io.music_assistant.client.data.model.server.ServerMediaItem
import io.music_assistant.client.utils.DataConnectionState
import io.music_assistant.client.utils.SessionState
import io.music_assistant.client.utils.myJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.time.Clock

sealed interface DailyRecommendationsState {
    data object Unavailable : DailyRecommendationsState
    data object Loading : DailyRecommendationsState
    data object Empty : DailyRecommendationsState
    data object Failed : DailyRecommendationsState
    data class Ready(val tracks: List<Track>, val basis: Basis) : DailyRecommendationsState

    enum class Basis { PERSONAL, NO_HISTORY, HISTORY_UNAVAILABLE, NO_MATCH }
}

/** Reads only from the active MA server. History and rankings are never uploaded or persisted. */
@OptIn(ExperimentalCoroutinesApi::class)
class DailyRecommendations(private val api: ServiceClient, scope: CoroutineScope) {
    private val retry = MutableStateFlow(0)
    private val factory = MediaItemFactory(api)

    private val utcDays = flow {
        while (true) {
            emit(Clock.System.now().epochSeconds / 86_400)
            delay(30_000)
        }
    }.distinctUntilChanged()

    val state: StateFlow<DailyRecommendationsState> = combine(
        api.sessionState.map { it.dailyAccount() }.distinctUntilChanged(), utcDays, retry,
    ) { account, day, _ -> account to day }
        .transformLatest { (account, day) ->
            if (account == null) {
                emit(DailyRecommendationsState.Unavailable)
            } else {
                emit(DailyRecommendationsState.Loading)
                val result = withTimeoutOrNull(25_000) { load(account, day) }
                if (api.sessionState.value.dailyAccount() == account) {
                    emit(result ?: DailyRecommendationsState.Failed)
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Lazily, DailyRecommendationsState.Unavailable)

    /** Call only for an explicit retry, not on recomposition or on every page visit. */
    fun retry() = retry.update { it + 1 }

    private suspend fun load(account: Account, day: Long): DailyRecommendationsState {
        val history = withTimeoutOrNull(10_000) { tracks(PlaybackHistory.request(limit = 200)) }
        if (api.sessionState.value.dailyAccount() != account) return DailyRecommendationsState.Unavailable
        val library = tracks(Request.Track.list(limit = 500)) ?: return DailyRecommendationsState.Failed
        val result = rankDailyTracks(history, library, day, account.userId.hashCode() xor account.serverId.hashCode())
        val tracks = result.rows.mapNotNull { factory.create(it) as? Track }
        return if (tracks.isEmpty()) DailyRecommendationsState.Empty else DailyRecommendationsState.Ready(tracks, result.basis)
    }

    private suspend fun tracks(request: Request): List<ServerMediaItem>? {
        val payload = api.sendRequest(request).getOrNull()?.result ?: return null
        // Avoid Answer.resultAs: its decode-failure log includes the RPC payload.
        return try {
            myJson.decodeFromJsonElement<List<ServerMediaItem>>(payload)
        } catch (_: SerializationException) {
            null
        }
    }

    // Include the proven token in equality so a reauthentication invalidates in-flight work.
    private class Account(val serverId: String, val userId: String, private val token: String) {
        override fun equals(other: Any?) = other is Account && serverId == other.serverId &&
            userId == other.userId && token == other.token
        override fun hashCode() = 31 * (31 * serverId.hashCode() + userId.hashCode()) + token.hashCode()
    }

    private fun SessionState.dailyAccount(): Account? {
        val connected = this as? SessionState.Connected ?: return null
        val auth = connected.dataConnectionState as? DataConnectionState.Authenticated ?: return null
        val userId = connected.user?.userId?.takeIf { it.isNotBlank() } ?: return null
        return Account(auth.serverInfo.serverId, userId, auth.token)
    }
}
