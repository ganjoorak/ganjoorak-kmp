package net.ganjoorak.app.ui.poem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.ui.menu.LocalPersistentNavPadding

/**
 * Actions for the poem currently on screen. The poem screens publish them and
 * the shell draws them: in the phone's single pill ([net.ganjoorak.app.ui.menu.AppPill])
 * or in the desktop side rail.
 */
data class PoemChrome(
    val poem: Poem,
    val isSaved: Boolean,
    val isPlaying: Boolean,
    val onToggleSave: () -> Unit,
    val onShare: () -> Unit,
    val onPlay: () -> Unit,
    val onOpenPoet: ((String) -> Unit)?,
    val onPlayLongPress: () -> Unit = {},
)

class PoemChromeHost {
    var current by mutableStateOf<PoemChrome?>(null)
}

val LocalPoemChromeHost = staticCompositionLocalOf { PoemChromeHost() }

/**
 * Space reserved under a poem so verses are not hidden by the floating pill:
 * the shell's persistent bottom padding (the pill and the system inset on
 * phone, nothing on desktop where the actions sit in the side rail).
 */
@Composable
fun poemChromeBottomSpace(): Dp = LocalPersistentNavPadding.current.calculateBottomPadding()

/**
 * Publishes the poem's actions for the shell to draw. This composes no UI of
 * its own; the pill / rail is owned by the shell.
 */
@Composable
fun PoemFloatingControls(
    poem: Poem?,
    isSaved: Boolean,
    isPlaying: Boolean,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onPlay: () -> Unit,
    onOpenPoet: ((String) -> Unit)?,
    onPlayLongPress: () -> Unit = {},
) {
    val host = LocalPoemChromeHost.current
    DisposableEffect(poem, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet, onPlayLongPress) {
        val published = poem?.let {
            PoemChrome(it, isSaved, isPlaying, onToggleSave, onShare, onPlay, onOpenPoet, onPlayLongPress)
        }
        host.current = published
        onDispose {
            if (host.current === published) host.current = null
        }
    }
}
