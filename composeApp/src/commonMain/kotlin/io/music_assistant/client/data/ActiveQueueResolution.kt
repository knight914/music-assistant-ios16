package io.music_assistant.client.data

import io.music_assistant.client.data.model.client.Player
import io.music_assistant.client.data.model.client.QueueInfo

/** Resolve only known MA queues; external sources (Roon etc.) are never queue ids. */
internal fun resolveActiveQueue(player: Player, players: List<Player>, queues: List<QueueInfo>): QueueInfo? {
    val visited = mutableSetOf<String>()
    fun resolve(current: Player): QueueInfo? {
        if (!visited.add(current.id)) return null
        val parent = current.syncedTo?.takeIf { it != current.id }
            ?: current.activeGroup?.takeIf { it != current.id }
        players.firstOrNull { it.id == parent }?.let { return resolve(it) }
        return queues.firstOrNull { it.id == (current.queueId ?: current.id) }
    }
    return resolve(player)
}

internal fun selectionAfterTransfer(current: String?, target: String, succeeded: Boolean): String? =
    if (succeeded) target else current
