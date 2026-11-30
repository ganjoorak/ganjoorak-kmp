package net.ganjoorak.app.ui.poem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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

/** Narrower than the action slots so the selection bar fits a phone's width. */
private val SelectionSlotWidth = 44.dp

/**
 * The contents of the pill while picking مصرع to share, Spotify-lyrics
 * style: close, the count (or «مصرع‌ها را انتخاب کنید»), copy, «در صفحهٔ من»
 * and the primary share. On phone the app pill swaps its action row for this;
 * with the desktop side rail it floats in [PoemSelectionBar].
 */
@Composable
fun PoemSelectionRow(selection: PoemSelectionChrome, modifier: Modifier = Modifier) {
    val pill = LocalPillColors.current
    val hasLines = selection.count > 0
    Row(
        modifier.widthIn(max = 520.dp).fillMaxWidth().height(PillBarHeight).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PillIconButton("لغو انتخاب", Icons.Filled.Close, selection.onClose, minWidth = SelectionSlotWidth)
        AnimatedContent(
            targetState = selection.count,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "selectionCount",
        ) { count ->
            Text(
                if (count == 0) "مصرع‌ها را انتخاب کنید" else "${count.toPersianDigits()} مصرع",
                style = MaterialTheme.typography.titleSmall,
                color = if (count == 0) pill.contentVariant else pill.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedVisibility(visible = hasLines) {
            Row {
                PillIconButton("کپی", Icons.Outlined.ContentCopy, selection.onCopy, minWidth = SelectionSlotWidth)
                if (selection.signedIn) {
                    PillIconButton(
                        if (selection.saving) "در حال ذخیره…" else "در صفحهٔ من",
                        Icons.Outlined.FormatQuote,
                        { if (!selection.saving) selection.onSave() },
                        minWidth = SelectionSlotWidth,
                    )
                } else {
                    PillIconButton("برای گذاشتن در صفحه وارد شوید", Icons.AutoMirrored.Outlined.Login, selection.onLogin, minWidth = SelectionSlotWidth)
                }
            }
        }
        Button(
            onClick = selection.onShare,
            enabled = hasLines,
            colors = ButtonDefaults.buttonColors(
                containerColor = pill.accent,
                contentColor = pill.onAccent,
                disabledContainerColor = pill.innerInactive,
                disabledContentColor = pill.contentVariant,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.height(44.dp),
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("اشتراک", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** [PoemSelectionRow] in its own pill, for layouts without the app pill (the desktop side rail). */
@Composable
fun PoemSelectionBar(selection: PoemSelectionChrome, modifier: Modifier = Modifier) {
    val pill = LocalPillColors.current
    Surface(
        modifier = modifier.widthIn(max = 520.dp),
        shape = PillShape,
        color = pill.container,
        contentColor = pill.content,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, pill.border),
    ) {
        PoemSelectionRow(selection)
    }
}
