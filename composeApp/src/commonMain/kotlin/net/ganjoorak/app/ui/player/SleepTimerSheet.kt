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

// Adapted from Twine's SleepTimerBottomSheet
// (reader/page/ui/MediaControls.kt, github.com/msasikanth/twine, GPL-3.0),
// kept verbatim in structure: the title, the radio list — off, end of
// track, 15/30/45/60 minutes — the 12dp item shape, the colours. What
// changed is only the shell and the words: it opens through OUR ModalSheet
// (Twine opens it through its AdaptiveSheet — a dialog on wide windows —
// which this app also has now, but the sleep timer stays a sheet here),
// and the labels are Persian.

package net.ganjoorak.app.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.player.SleepTimerOption
import net.ganjoorak.app.ui.components.ModalSheet
import net.ganjoorak.app.util.toPersianDigits

private val SleepTimerMinutes = listOf(15, 30, 45, 60)
private val SleepTimerItemShape = RoundedCornerShape(12.dp)

/** Twine's sleep-timer sheet for our recitations. Durations fit a poem: off, end of this recitation, or 15–60 minutes. */
@Composable
fun SleepTimerSheet(
    selectedOption: SleepTimerOption,
    onOptionSelected: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 16.dp, bottom = 24.dp)
                    .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "تایمر خواب",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            SleepTimerOptionItem(
                label = "خاموش",
                isSelected = selectedOption is SleepTimerOption.None,
                onClick = { onOptionSelected(SleepTimerOption.None) },
            )

            SleepTimerOptionItem(
                label = "پایان خوانش",
                isSelected = selectedOption is SleepTimerOption.EndOfTrack,
                onClick = { onOptionSelected(SleepTimerOption.EndOfTrack) },
            )

            SleepTimerMinutes.forEach { minutes ->
                val option = SleepTimerOption.Minutes(minutes)
                SleepTimerOptionItem(
                    label = "${minutes.toPersianDigits()} دقیقه",
                    isSelected = selectedOption == option,
                    onClick = { onOptionSelected(option) },
                )
            }
        }
    }
}

@Composable
private fun SleepTimerOptionItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(SleepTimerItemShape)
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
            colors =
                RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.outline,
                ),
        )

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
