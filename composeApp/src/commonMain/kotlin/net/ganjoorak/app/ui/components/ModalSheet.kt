/*
 * Copyright 2026 Sasikanth Miriyampalli
 *
 * Licensed under the GPL, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.gnu.org/licenses/gpl-3.0.en.html
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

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
 * A [ModalBottomSheet] that swaps the drag handle for a full width row with an end aligned close
 * button on desktop, where dismissing with a pointer is expected instead of a swipe.
 *
 * Adapted from Twine (https://github.com/msasikanth/twine), GPL-3.0 — only the package, the
 * close icon, the close label, the desktop check and the sheet-state factory are adapted to
 * this app: Twine's `CircularIconButton` is our own [FloatingIconButton], the label is the
 * literal "بستن" as used elsewhere in the app (we have no string resource for it), Twine's
 * `platform` check is our [usesSideNavigation], and Twine's
 * `rememberBottomSheetState(Hidden, enabledValues = {Hidden, Expanded})` does not exist in our
 * pinned material3 1.4.0, so the default state is the 1.4.0 equivalent
 * `rememberModalBottomSheetState(skipPartiallyExpanded = true)` — same behaviour, hidden or
 * fully expanded only. The `contentWindowInsets` parameter is dropped for the same reason:
 * Twine defaults it to `BottomSheetDefaults.modalWindowInsets`, which also does not exist in
 * 1.4.0, so [ModalBottomSheet] applies its own built-in default instead (the same inset).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModalSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = BottomSheetDefaults.ContainerColor,
  contentColor: Color = contentColorFor(containerColor),
  sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDesktop = usesSideNavigation
  val coroutineScope = rememberCoroutineScope()

  ModalBottomSheet(
    modifier = modifier,
    onDismissRequest = onDismissRequest,
    containerColor = containerColor,
    contentColor = contentColor,
    sheetState = sheetState,
    dragHandle = if (isDesktop) null else ({ BottomSheetDefaults.DragHandle() }),
  ) {
    if (isDesktop) {
      Box(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
        FloatingIconButton(
          modifier = Modifier.align(Alignment.CenterEnd),
          icon = Icons.Filled.Close,
          description = "بستن",
          onClick = {
            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
          },
        )
      }
    }

    content()
  }
}
