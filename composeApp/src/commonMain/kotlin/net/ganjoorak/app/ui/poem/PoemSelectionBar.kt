package net.ganjoorak.app.ui.poem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillBarSlotWidth
import net.ganjoorak.app.ui.components.PillIconButton
import net.ganjoorak.app.ui.components.PillShape
import net.ganjoorak.app.ui.theme.LocalPillColors
import net.ganjoorak.app.util.toPersianDigits

/** 0-based quote-line indices picked in the poem viewer. */
data class LineSelection(val lines: Set<Int> = emptySet()) {
    val count: Int get() = lines.size

    /** The contiguous span a saved quote covers; quotes are stored as ranges. */
    val range: IntRange? get() = if (lines.isEmpty()) null else lines.min()..lines.max()

    fun toggle(index: Int): LineSelection = LineSelection(if (index in lines) lines - index else lines + index)
}

/**
 * The bar while picking مصرع to share, Spotify-lyrics style: the lines are
 * tapped in the poem itself and this dark pill (the same [PillColors] as the
 * app pill) carries the count, copy, «در صفحهٔ من» and the primary share.
 */
@Composable
fun PoemSelectionBar(
    lineCount: Int,
    signedIn: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onLogin: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = LocalPillColors.current
    val hasLines = lineCount > 0
    Surface(
        modifier = modifier.widthIn(max = 520.dp).fillMaxWidth(),
        shape = PillShape,
        color = pill.container,
        contentColor = pill.content,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, pill.border),
    ) {
        Row(
            Modifier.height(PillBarHeight).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PillIconButton("لغو انتخاب", Icons.Filled.Close, onClose, minWidth = PillBarSlotWidth)
            AnimatedContent(
                targetState = lineCount,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "selectionCount",
            ) { count ->
                Text(
                    if (count == 0) "مصرع‌ها را لمس کنید" else "${count.toPersianDigits()} مصرع",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (count == 0) pill.contentVariant else pill.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedVisibility(visible = hasLines) {
                Row {
                    PillIconButton("کپی", Icons.Outlined.ContentCopy, onCopy, minWidth = PillBarSlotWidth)
                    if (signedIn) {
                        PillIconButton(
                            if (saving) "در حال ذخیره…" else "در صفحهٔ من",
                            Icons.Outlined.FormatQuote,
                            { if (!saving) onSave() },
                            minWidth = PillBarSlotWidth,
                        )
                    } else {
                        PillIconButton("برای گذاشتن در صفحه وارد شوید", Icons.AutoMirrored.Outlined.Login, onLogin, minWidth = PillBarSlotWidth)
                    }
                }
            }
            Button(
                onClick = onShare,
                enabled = hasLines,
                colors = ButtonDefaults.buttonColors(
                    containerColor = pill.accent,
                    contentColor = pill.onAccent,
                    disabledContainerColor = pill.innerInactive,
                    disabledContentColor = pill.contentVariant,
                ),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("اشتراک", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
