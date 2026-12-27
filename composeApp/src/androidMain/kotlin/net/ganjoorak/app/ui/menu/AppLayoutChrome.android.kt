package net.ganjoorak.app.ui.menu

import androidx.compose.runtime.Composable
import net.ganjoorak.app.data.PoemRef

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
    PhoneAppChrome(onOpenPoem = onOpenPoem, navContent = navContent)
}
