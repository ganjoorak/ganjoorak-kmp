package net.ganjoorak.app.ui.poets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import net.ganjoorak.app.data.PoemRef

/**
 * Wide windows: the poets list on one side and the chosen poet's page beside it, so choosing a
 * poet does not leave the list. Narrow windows never use this; they push the poet page instead.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PoetsListDetail(
    onBack: (() -> Unit)?,
    onOpenDownloads: () -> Unit,
    onOpenPoem: (PoemRef) -> Unit,
    onOpenCategory: (Int) -> Unit,
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    ListDetailPaneScaffold(
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        listPane = {
            AnimatedPane {
                PoetsScreen(
                    onBack = onBack,
                    onOpenPoet = { key -> scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, key) } },
                    onOpenDownloads = onOpenDownloads,
                )
            }
        },
        detailPane = {
            AnimatedPane {
                val key = navigator.currentDestination?.contentKey
                if (key == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("یک شاعر را انتخاب کنید", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    PoetScreen(
                        poetKey = key,
                        onBack = null,
                        onOpenPoem = onOpenPoem,
                        onOpenCategory = onOpenCategory,
                    )
                }
            }
        },
    )
}
