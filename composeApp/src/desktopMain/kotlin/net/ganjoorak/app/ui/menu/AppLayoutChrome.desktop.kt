package net.ganjoorak.app.ui.menu

import androidx.compose.runtime.Composable
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.platform.usesSideNavigation

@Composable
actual fun AppLayoutChrome(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPoem: (PoemRef) -> Unit,
    navContent: @Composable () -> Unit,
) {
    if (usesSideNavigation) {
        DesktopAppChrome(
            current = current,
            favoritesCount = favoritesCount,
            hasUnseenStories = hasUnseenStories,
            onSelect = onSelect,
            onOpenSearch = onOpenSearch,
            navContent = navContent,
        )
    } else {
        PhoneAppChrome(onOpenPoem = onOpenPoem, navContent = navContent)
    }
}
