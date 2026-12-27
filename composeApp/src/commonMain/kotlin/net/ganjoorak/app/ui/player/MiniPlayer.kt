package net.ganjoorak.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.data.Recitation
import net.ganjoorak.app.ui.theme.LocalPillColors
import net.ganjoorak.app.util.toPersianDigits

/** Whether the player is expanded out of the phone pill. Hoisted so a poem's play button can open it on long-press, and the author strip can open it on tap. Desktop reads the same flag for its queue. */
class RecitationListHost {
    var open by mutableStateOf(false)

    /** The poet panel (avatar, name, book path, descriptions), grown out of the same pill. */
    var poetOpen by mutableStateOf(false)
}

val LocalRecitationListHost = staticCompositionLocalOf { RecitationListHost() }

/** Native Material 3 Slider. Lives in the LTR media-controls row, so it stays LTR in RTL chrome. Internal: reused by the desktop wide bar. */
@Composable
internal fun SeekSlider(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    /** True in the dark pills (unified bar, mini-player): the thumb and the played track go light, or the scheme's dark primary would vanish on the dark container. Desktop passes false and keeps the scheme defaults. */
    onDarkPill: Boolean = false,
) {
    val pill = LocalPillColors.current
    var dragging by remember { mutableStateOf<Float?>(null) }
    val fraction = dragging
        ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Slider(
        value = fraction,
        onValueChange = { value ->
            if (durationMs <= 0) return@Slider
            dragging = value
            onSeek((value * durationMs).toLong())
        },
        onValueChangeFinished = { dragging = null },
        enabled = durationMs > 0,
        colors = if (onDarkPill) {
            SliderDefaults.colors(
                thumbColor = pill.content,
                activeTrackColor = pill.content,
                inactiveTrackColor = pill.contentVariant.copy(alpha = 0.35f),
            )
        } else {
            SliderDefaults.colors()
        },
        modifier = modifier,
    )
}

// Internal: reused by the desktop wide bar.
@Composable
internal fun RecitationQueue(
    recitations: List<Recitation>,
    currentId: Int?,
    isPlaying: Boolean,
    onSelect: (Recitation) -> Unit,
    /** True in the dark pills (unified bar, mini-player): rows go transparent / inner-active instead of the scheme's light surface / secondaryContainer, which would read as white slabs on the dark container. Desktop passes false and keeps the scheme defaults. */
    onDarkPill: Boolean = false,
) {
    val pill = LocalPillColors.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("خوانش‌ها", style = MaterialTheme.typography.titleSmall)
                Text(
                    recitations.size.toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onDarkPill) pill.contentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            recitations.forEach { recitation ->
                val selected = recitation.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelect(recitation) }
                        .background(
                            if (onDarkPill) {
                                if (selected) pill.innerActive else Color.Transparent
                            } else {
                                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            recitation.artist.ifBlank { recitation.title },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (recitation.title.isNotBlank() && recitation.title != recitation.artist) {
                            Text(
                                recitation.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (onDarkPill) pill.contentVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (selected && isPlaying) {
                        Icon(
                            Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (onDarkPill) pill.innerActiveContent else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        HorizontalDivider()
    }
}

/** Website-style `m:ss`, Western digits, LTR media clocks. Internal: reused by the desktop wide bar. */
internal fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
