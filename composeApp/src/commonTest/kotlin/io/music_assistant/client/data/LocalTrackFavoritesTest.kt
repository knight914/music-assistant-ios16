package io.music_assistant.client.data

import com.russhwolf.settings.MapSettings
import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.data.model.client.items.Track
import io.music_assistant.client.data.model.server.ServerMediaItem
import io.music_assistant.client.data.model.server.StubServiceClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalTrackFavoritesTest {
    private fun track(provider: String = "qqmusic--fixture", id: String = "123") =
        MediaItemFactory(StubServiceClient()).create(ServerMediaItem(id, provider, "Example", mediaType = "track", uri = "https://stream.invalid/song?token=secret")) as Track

    @Test fun saveReloadAndRemoveDoNotUseServerFavoritesOrStreamUri() {
        val settings = MapSettings()
        val first = LocalTrackFavorites(settings)
        first.toggle(track())
        assertEquals("qqmusic--fixture://track/123", first.tracks.value.single().uri)
        val raw = settings.getString("local_track_favorites_v1", "")
        assertFalse(raw.contains("secret"))
        assertFalse(raw.contains("stream.invalid"))
        val reloaded = LocalTrackFavorites(settings)
        assertTrue(reloaded.contains(track()))
        reloaded.toggle(track())
        assertTrue(LocalTrackFavorites(settings).tracks.value.isEmpty())
    }
    @Test fun sameTitleDifferentIdentityIsNotMerged() {
        val store = LocalTrackFavorites(MapSettings())
        store.toggle(track(id = "1")); store.toggle(track(id = "2"))
        assertEquals(2, store.tracks.value.size)
    }
    @Test fun badStorageAndStreamIdentitiesFailClosed() {
        val settings = MapSettings()
        settings.putString("local_track_favorites_v1", "not json")
        assertTrue(LocalTrackFavorites(settings).tracks.value.isEmpty())
        assertFalse(LocalTrackFavorites.safeIdentity("https", "https://stream.invalid/?token=secret"))
        assertFalse(LocalTrackFavorites.safeIdentity("qqmusic", "track?token=secret"))
    }
}
