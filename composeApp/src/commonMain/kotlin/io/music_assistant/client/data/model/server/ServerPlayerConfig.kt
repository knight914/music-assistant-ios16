package io.music_assistant.client.data.model.server

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The `config/players/get` answer, cut to the entries. The server builds [values] from the entries
 * that the player offers in its current state, so a missing key means that the player has no such
 * setting right now.
 *
 * A player with output protocols (a device that the server reaches over more than one protocol)
 * carries the entries of its native output under their bare key, and the entries of each other
 * protocol player under `<protocol player id>||protocol||<key>`. A save on the parent with the
 * prefixed key goes to the protocol player.
 */
@Serializable
data class ServerPlayerConfig(
    val values: Map<String, ServerConfigEntry> = emptyMap(),
) {
    /** Select across supported delay types before considering fallback outputs. Ambiguity fails closed. */
    fun synchronizationEntry(): Pair<String, ServerConfigEntry>? {
        val keys = setOf("sendspin_static_delay", "sync_adjust")
        val candidates = values.filterKeys { key ->
            val protocol = key.substringBeforeLast(PROTOCOL_SPLITTER, "")
            key.substringAfterLast(PROTOCOL_SPLITTER) in keys &&
                (protocol.isEmpty() || values[protocol + PROTOCOL_SPLITTER + "enabled"]?.booleanValue != false)
        }
        val preferred = values[PREFERRED_OUTPUT_PROTOCOL]?.stringValue
        val selected = when (preferred) {
            null -> candidates.filterKeys { PROTOCOL_SPLITTER !in it }.ifEmpty { candidates }
            "auto" -> candidates
            else -> candidates.filterKeys { it.substringBefore(PROTOCOL_SPLITTER, NATIVE) == preferred }
        }
        return selected.entries.singleOrNull()?.let { it.key to it.value }
    }

    companion object {
        const val PROTOCOL_SPLITTER = "||protocol||"
        private const val PREFERRED_OUTPUT_PROTOCOL = "preferred_output_protocol"
        private const val NATIVE = "native"
    }
}

/** One entry of a player config. A null [value] means that [defaultValue] applies. */
@Serializable
data class ServerConfigEntry(
    val value: JsonElement? = null,
    @SerialName("default_value") val defaultValue: JsonElement? = null,
    val range: List<Int>? = null,
    @SerialName("read_only") val readOnly: Boolean = false,
    @SerialName("requires_reload") val requiresReload: Boolean? = null,
    @SerialName("immediate_apply") val immediateApply: Boolean? = null,
) {
    private val effective: JsonPrimitive? get() = (value?.takeUnless { it == JsonNull } ?: defaultValue) as? JsonPrimitive

    /** The effective integer value, or null for an entry of another type. */
    val intValue: Int? get() = effective?.takeUnless { it.isString }?.intOrNull

    val booleanValue: Boolean? get() = effective?.takeUnless { it.isString }?.booleanOrNull

    /** The effective string value, or null for an entry of another type. */
    val stringValue: String? get() = effective?.takeIf { it.isString }?.content

    /** The `(min, max)` range as a Kotlin range, or null if the entry has none. */
    val intRange: IntRange? get() = range?.takeIf { it.size == 2 && it[0] <= it[1] }?.let { it[0]..it[1] }
}
