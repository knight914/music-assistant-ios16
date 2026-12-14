// Compose layout values (sizes, alphas, animation durations) are visual design tokens.
@file:Suppress("MagicNumber")

package io.music_assistant.client.ui.compose.home.players

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.music_assistant.client.data.PlaybackHistoryStatus
import io.music_assistant.client.data.PlaybackHistoryTrack
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.common_done
import musicassistantclient.composeapp.generated.resources.history_add_to_queue
import musicassistantclient.composeapp.generated.resources.history_empty
import musicassistantclient.composeapp.generated.resources.history_loading
import musicassistantclient.composeapp.generated.resources.history_more
import musicassistantclient.composeapp.generated.resources.history_play_all
import musicassistantclient.composeapp.generated.resources.history_play_now
import musicassistantclient.composeapp.generated.resources.history_ready
import musicassistantclient.composeapp.generated.resources.history_refresh
import musicassistantclient.composeapp.generated.resources.history_title
import musicassistantclient.composeapp.generated.resources.history_unavailable
import org.jetbrains.compose.resources.stringResource

/**
 * Server playback history as a native bottom sheet: the sheet slides over the player on iOS
 * instead of a centered Android-style dialog, rows play on tap, and the overflow menu queues a
 * track without closing the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackHistoryDialog(
    tracks: List<PlaybackHistoryTrack>,
    status: PlaybackHistoryStatus,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (PlaybackHistoryTrack) -> Unit,
    onPlayAll: () -> Unit,
    onEnqueue: (PlaybackHistoryTrack) -> Unit = {},
    playAllUnavailableReason: String? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        scrimColor = Color.Black.copy(alpha = 0.25f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        PlaybackHistoryContent(
            tracks = tracks,
            status = status,
            onDismiss = onDismiss,
            onRefresh = onRefresh,
            onPlay = onPlay,
            onPlayAll = onPlayAll,
            onEnqueue = onEnqueue,
            playAllUnavailableReason = playAllUnavailableReason,
        )
    }
}

/** The sheet body; separate so compose tests render it without a modal window. */
@Composable
internal fun PlaybackHistoryContent(
    tracks: List<PlaybackHistoryTrack>,
    status: PlaybackHistoryStatus,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (PlaybackHistoryTrack) -> Unit,
    onPlayAll: () -> Unit,
    onEnqueue: (PlaybackHistoryTrack) -> Unit = {},
    playAllUnavailableReason: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.85f)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .testTag("history-panel"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.history_title, tracks.size),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.history_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // iOS sheets dismiss with a plain "Done", not a Material close glyph.
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("history-done")) {
                Text(stringResource(Res.string.common_done))
            }
        }

        Text(
            text = stringResource(
                when (status) {
                    PlaybackHistoryStatus.IDLE -> Res.string.history_ready
                    PlaybackHistoryStatus.LOADING -> Res.string.history_loading
                    PlaybackHistoryStatus.UNAVAILABLE -> Res.string.history_unavailable
                    PlaybackHistoryStatus.READY -> Res.string.history_ready
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )

        FilledTonalButton(
            onClick = onPlayAll,
            enabled = tracks.isNotEmpty() && playAllUnavailableReason == null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("history-play-all"),
        ) {
            Text(stringResource(Res.string.history_play_all))
        }
        if (tracks.isNotEmpty() && playAllUnavailableReason != null) {
            Text(
                text = playAllUnavailableReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp)
                .testTag("history-list"),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (tracks.isEmpty()) {
                item {
                    Text(
                        text = stringResource(Res.string.history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(tracks, key = { it.uri }) { track ->
                HistoryRow(
                    track = track,
                    onPlay = { onPlay(track) },
                    onEnqueue = { onEnqueue(track) },
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(
    track: PlaybackHistoryTrack,
    onPlay: () -> Unit,
    onEnqueue: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            if (track.imageUrl != null) {
                AsyncImage(
                    model = track.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Text("♪", color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = track.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = track.artist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.history_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.history_play_now)) },
                    onClick = {
                        menuOpen = false
                        onPlay()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.history_add_to_queue)) },
                    onClick = {
                        menuOpen = false
                        onEnqueue()
                    },
                )
            }
        }
    }
}
