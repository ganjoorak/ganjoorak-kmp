package net.ganjoorak.app.ui.menu

import androidx.compose.runtime.Composable
import net.ganjoorak.app.data.PoemRef

/**
 * Platform shell around the back stack.
 *
 * Android always uses [PhoneAppChrome]: the content with ONE floating pill
 * over it (see [AppPill]). Desktop uses the floating side rail, unless
 * `GANJOORAK_NAV=bar` forces the phone chrome. The rail lives only in
 * desktopMain so desktop changes cannot leak into the Android APK.
 */
@Composable
expect fun AppLayoutChrome(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPoem: (PoemRef) -> Unit,
    navContent: @Composable () -> Unit,
)
