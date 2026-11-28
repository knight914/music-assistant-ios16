package io.music_assistant.client.data.model.server

import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.utils.myJson
import kotlin.test.Test
import kotlin.test.assertEquals

/** Sanitized real API shapes: translation_key is null on the installed server. */
class ProviderDiscoveryMappingTest {
    private val factory = MediaItemFactory(StubServiceClient()) { "zh-Hans-CN" }
    private fun mapped(provider: String, id: String, type: String, name: String): String? {
        val json = """{"item_id":"$id","provider":"$provider","name":"$name","media_type":"$type","translation_key":null,"uri":"$provider://$type/$id"}"""
        return factory.create(myJson.decodeFromString<ServerMediaItem>(json))?.name
    }

    @Test fun realNullKeyDiscoveryResponsesReachDisplayModels() {
        assertEquals("私人电台", mapped("neteasecloudmusic--fixture", "recommended_radios", "folder", "Personal Radio"))
        assertEquals("私人 FM", mapped("neteasecloudmusic--fixture", "personal_fm_dynamic", "playlist", "Personal FM"))
        assertEquals("心动模式", mapped("neteasecloudmusic--fixture", "heart_mode_dynamic:123:456", "playlist", "Heart Mode"))
        assertEquals("LX 电台", mapped("lxmusic--fixture", "recommended_radios", "folder", "LX Radio"))
        assertEquals("LX 电台", mapped("lxmusic--fixture", "list:fm:radio", "playlist", "LX Radio"))
        assertEquals("推荐新歌", mapped("qqmusic--fixture", "new_songs", "folder", "Recommended new tracks"))
        assertEquals("推荐新歌", mapped("neteasecloudmusic--fixture", "recommended_new_songs", "folder", "Recommended new tracks"))
    }

    @Test fun userNamesAndOtherProvidersAreUnchanged() {
        assertEquals("Heart Mode", mapped("neteasecloudmusic--fixture", "12345", "playlist", "Heart Mode"))
        assertEquals("Personal Radio", mapped("other--fixture", "recommended_radios", "folder", "Personal Radio"))
        assertEquals("Personal FM", mapped("neteasecloudmusic--fixture", "personal_fm_dynamic", "track", "Personal FM"))
        assertEquals("Custom radio", mapped("lxmusic--fixture", "list:fm:radio", "playlist", "Custom radio"))
        assertEquals("Heart Mode", mapped("neteasecloudmusic--fixture", "heart_mode_dynamic:custom", "playlist", "Heart Mode"))
    }
}
