package net.ganjoorak.app.ui.poem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.ui.components.PillBarHeight
import net.ganjoorak.app.ui.components.PillIconButton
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
 * (signed out it asks to log in instead of saving) and the primary share. On phone the app pill swaps its action row for this;
 * with the desktop side rail it floats in [PoemSelectionBar].
 */
@Composable
fun PoemSelectionRow(selection: PoemSelectionChrome, modifier: Modifier = Modifier) {
    Row(
        modifier.widthIn(max = 520.dp).fillMaxWidth().height(PillBarHeight).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PillIconButton("لغو انتخاب", Icons.Filled.Close, selection.onClose, minWidth = SelectionSlotWidth)
        SelectionCount(selection.count, Modifier.weight(1f))
        SelectionActions(selection)
    }
}

@Composable
private fun SelectionCount(count: Int, modifier: Modifier = Modifier) {
    val pill = LocalPillColors.current
    AnimatedContent(
        targetState = count,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "selectionCount",
    ) { n ->
        Text(
            if (n == 0) "مصرع‌ها را انتخاب کنید" else "${n.toPersianDigits()} مصرع",
            style = MaterialTheme.typography.titleSmall,
            color = if (n == 0) pill.contentVariant else pill.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectionActions(selection: PoemSelectionChrome) {
    val pill = LocalPillColors.current
    val hasLines = selection.count > 0
    AnimatedVisibility(visible = hasLines) {
        Row {
            PillIconButton("کپی", Icons.Outlined.ContentCopy, selection.onCopy, minWidth = SelectionSlotWidth)
            PillIconButton(
                if (selection.saving) "در حال ذخیره…" else "در صفحهٔ من",
                Icons.Outlined.FormatQuote,
                {
                    when {
                        !selection.signedIn -> selection.onLogin()
                        !selection.saving -> selection.onSave()
                    }
                },
                minWidth = SelectionSlotWidth,
            )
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

/** The same actions in a [HorizontalFloatingToolbar], for layouts without the app pill (the desktop side rail). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PoemSelectionBar(selection: PoemSelectionChrome, modifier: Modifier = Modifier) {
    val pill = LocalPillColors.current
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier.widthIn(max = 520.dp),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = pill.container,
            toolbarContentColor = pill.content,
        ),
        leadingContent = {
            PillIconButton("لغو انتخاب", Icons.Filled.Close, selection.onClose, minWidth = SelectionSlotWidth)
        },
        trailingContent = { SelectionActions(selection) },
        content = { SelectionCount(selection.count) },
    )
}
