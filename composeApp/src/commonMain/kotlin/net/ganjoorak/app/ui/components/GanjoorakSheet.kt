package net.ganjoorak.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.ganjoorak.app.platform.usesSideNavigation

/**
 * The app's one bottom-sheet shell, after the sheet Twine uses: a plain
 * Material 3 modal sheet that is only ever hidden or fully expanded — never
 * partially expanded — with the standard drag handle on phone. On desktop
 * there is no swipe to dismiss, so the handle is replaced by a full-width row
 * with an end-aligned close button that hides the sheet before dismissing
 * it. Every sheet in the app goes through here; the desktop behaviour follows
 * [usesSideNavigation], the same flag that picks the side-rail shell.
 *
 * The sheet state is the material3 1.4.0 equivalent of Twine's
 * Hidden/Expanded-only state (`skipPartiallyExpanded = true`); the newer
 * `enabledValues` form Twine uses needs material3 1.13 and we stay on 1.9.0.
 * The window insets are left to [ModalBottomSheet]'s own default for the
 * same reason — `BottomSheetDefaults.modalWindowInsets` only exists in
 * newer material3, and the built-in default is that same inset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GanjoorakSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDesktop = usesSideNavigation
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = contentColor,
        dragHandle = if (isDesktop) null else ({ BottomSheetDefaults.DragHandle() }),
    ) {
        if (isDesktop) {
            Box(Modifier.fillMaxWidth().padding(24.dp)) {
                FloatingIconButton(
                    icon = Icons.Filled.Close,
                    description = "بستن",
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
        content()
    }
}
