package net.ganjoorak.app.ui.player

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.ui.components.AdaptiveSheet
import net.ganjoorak.app.ui.theme.LocalPillColors

/**
 * The full player, opened by tapping the pill's now-playing ring (or by
 * long-pressing the play button): scrubber, speed, ±30s, sleep timer and the
 * recitation queue on the pill's dark surface. Open state lives in
 * [LocalRecitationListHost]; it closes itself when playback stops.
 */
@Composable
fun PlayerSheet(onOpenPoem: (PoemRef) -> Unit) {
    val player = AppGraph.instance.player
    val state by player.state.collectAsState()
    val listHost = LocalRecitationListHost.current
    val pill = LocalPillColors.current

    LaunchedEffect(state.isActive) {
        if (!state.isActive) listHost.open = false
    }
    if (!listHost.open || !state.isActive) return

    AdaptiveSheet(
        onDismissRequest = { listHost.open = false },
        containerColor = pill.container,
        contentColor = pill.content,
    ) {
        ExpandedPlayer(
            player = player,
            state = state,
            onOpenPoem = {
                listHost.open = false
                onOpenPoem(it)
            },
        )
        if (state.recitations.isNotEmpty()) {
            RecitationQueue(
                recitations = state.recitations,
                currentId = state.recitation?.id,
                isPlaying = state.isPlaying,
                onDarkPill = true,
                onSelect = { player.playRecitation(it) },
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
