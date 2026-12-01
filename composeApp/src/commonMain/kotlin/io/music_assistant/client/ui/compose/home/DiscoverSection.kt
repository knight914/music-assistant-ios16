package io.music_assistant.client.ui.compose.home

import io.music_assistant.client.api.Request
import io.music_assistant.client.data.model.client.SortField
import io.music_assistant.client.data.model.client.SortOption
import io.music_assistant.client.data.model.client.items.AppMediaItem
import io.music_assistant.client.data.model.server.ListSort
import io.music_assistant.client.data.model.server.SortWire
import io.music_assistant.client.ui.compose.common.DataState
import kotlinx.serialization.Serializable

@Serializable
sealed interface DiscoverSection {
    @Serializable
    data object Liked : DiscoverSection

    @Serializable
    data object Shortcuts : DiscoverSection

    @Serializable
    data object Daily : DiscoverSection

    @Serializable
    data class Folder(val provider: String, val itemId: String, val title: String) : DiscoverSection
}

internal const val LIKED_PREVIEW_SIZE = 8
internal const val LIKED_PAGE_SIZE = 50

internal data class LikedMusicState(
    val items: DataState<List<AppMediaItem>> = DataState.Loading(),
    val nextOffset: Int = 0,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
)

internal fun likedTracksRequest(offset: Int, wire: SortWire, field: SortField) = Request.Track.list(
    favorite = true,
    limit = LIKED_PAGE_SIZE,
    offset = offset,
    sort = ListSort(SortOption(field, descending = true), wire),
)
