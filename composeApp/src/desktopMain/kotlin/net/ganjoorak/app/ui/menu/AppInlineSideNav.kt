package net.ganjoorak.app.ui.menu

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.resources.Res
import net.ganjoorak.app.resources.app_icon
import net.ganjoorak.app.ui.components.LocalAppActions
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.util.toPersianDigits
import org.jetbrains.compose.resources.painterResource

private data class NavDestination(
    val target: MenuTarget?,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val label: String,
)

private val PrimaryDestinations = listOf(
    NavDestination(MenuTarget.Home, Icons.Filled.Home, label = "صفحهٔ اصلی"),
    NavDestination(MenuTarget.Search, Icons.Filled.Search, label = "جست‌وجو"),
    NavDestination(
        MenuTarget.Favorites,
        Icons.Filled.FavoriteBorder,
        Icons.Filled.Favorite,
        "علاقه‌مندی‌ها",
    ),
    NavDestination(MenuTarget.Profile, Icons.Filled.AccountCircle, label = "حساب"),
)

/** Collapsed inline rail width, matching Twine's desktop rail. */
internal val DesktopRailWidth = 80.dp

/** Expanded inline drawer width; it pushes the content instead of overlaying it. */
internal val DesktopDrawerWidth = 340.dp

/**
 * Twine-style desktop navigation: an inline side pane in the window's row,
 * flush to the physical right (RTL leading) edge. Collapsed it is an 80dp
 * icon rail with the essential destinations; the header menu spring-expands
 * the pane to a wide drawer with every destination grouped like [AppMenu],
 * pushing the content narrower instead of overlaying it — no scrim. The
 * collapsed and expanded contents crossfade while the width animates, and
 * the pane clips its bounds so nothing reflows mid-animation. Selecting a
 * destination keeps the drawer open, as in Twine's inline mode.
 *
 * When [inline] is false (narrow window) the pane stays a collapsed rail and
 * the caller shows [AppExpandedNavDrawer] as a modal-like overlay instead.
 */
@Composable
fun AppInlineSideNav(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    inline: Boolean,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showExpanded = expanded && inline
    val progress by animateFloatAsState(
        targetValue = if (showExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.9f,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = 0.001f,
        ),
        label = "sideNavExpansion",
    )
    val colors = MaterialTheme.colorScheme

    Box(
        modifier
            .fillMaxHeight()
            .clipToBounds()
            .background(colors.surfaceContainerLow.copy(alpha = 0.96f))
            .layout { measurable, constraints ->
                val width = lerp(DesktopRailWidth, DesktopDrawerWidth, progress.coerceIn(0f, 1f))
                val widthPx = width.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(minWidth = widthPx, maxWidth = widthPx),
                )
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            },
    ) {
        Crossfade(targetState = showExpanded, label = "sideNavContent") { isExpanded ->
            if (isExpanded) {
                AppExpandedNavDrawer(
                    current = current,
                    favoritesCount = favoritesCount,
                    hasUnseenStories = hasUnseenStories,
                    onSelect = onSelect,
                    onOpenSearch = onOpenSearch,
                    onCollapse = { onExpandedChange(false) },
                    dismissOnSelection = false,
                    modifier = Modifier.requiredWidth(DesktopDrawerWidth).fillMaxHeight(),
                )
            } else {
                CollapsedRail(
                    current = current,
                    favoritesCount = favoritesCount,
                    hasUnseenStories = hasUnseenStories,
                    expanded = expanded,
                    onToggleExpanded = { onExpandedChange(!expanded) },
                    onSelect = onSelect,
                    onOpenSearch = onOpenSearch,
                    modifier = Modifier.requiredWidth(DesktopRailWidth).fillMaxHeight(),
                )
            }
        }
        VerticalDivider(
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            color = colors.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun CollapsedRail(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MenuToggleButton(
            expanded = expanded,
            hasUnseenStories = hasUnseenStories,
            onClick = onToggleExpanded,
        )
        Spacer(Modifier.height(20.dp))
        for (item in PrimaryDestinations) {
            RailDestinationItem(
                item = item,
                selected = current == item.target,
                badge = if (item.target == MenuTarget.Favorites) {
                    favoritesCount.takeIf { it > 0 }?.toPersianDigits()
                } else {
                    null
                },
                onClick = {
                    item.target?.let { target ->
                        if (target == MenuTarget.Search) onOpenSearch() else onSelect(target)
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.weight(1f))
        // The current poem's actions sit in the empty space under the
        // destinations, still inside the rail's narrow column.
        PoemRailActions(width = DesktopRailWidth, bottomPad = 4.dp)
    }
}

/**
 * The expanded drawer: every destination with labels, grouped like the
 * phone [AppMenu], plus stories. Used inline in the pane on wide windows
 * and as an overlay on narrow ones ([dismissOnSelection] there).
 */
@Composable
fun AppExpandedNavDrawer(
    current: MenuTarget?,
    favoritesCount: Int,
    hasUnseenStories: Boolean,
    onSelect: (MenuTarget) -> Unit,
    onOpenSearch: () -> Unit,
    onCollapse: () -> Unit,
    dismissOnSelection: Boolean,
    modifier: Modifier = Modifier,
) {
    val graph = AppGraph.instance
    val storyState by graph.stories.state.collectAsState()
    val openStories = LocalAppActions.current.openStories
    val colors = MaterialTheme.colorScheme

    fun go(target: MenuTarget) {
        if (target == MenuTarget.Search) onOpenSearch() else onSelect(target)
        if (dismissOnSelection) onCollapse()
    }

    Column(
        modifier
            .background(colors.surfaceContainerLow.copy(alpha = 0.96f))
            .padding(vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MenuToggleButton(
                expanded = true,
                hasUnseenStories = hasUnseenStories,
                onClick = onCollapse,
            )
            Spacer(Modifier.width(8.dp))
            Image(
                painter = painterResource(Res.drawable.app_icon),
                contentDescription = null,
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "گنجورک",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp),
        ) {
            DrawerDestinationItem(
                NavDestination(MenuTarget.Search, Icons.Filled.Search, label = "جست‌وجو"),
                selected = current == MenuTarget.Search,
            ) { go(MenuTarget.Search) }
            DrawerGroupTitle("کشف")
            DrawerDestinationItem(
                NavDestination(MenuTarget.Home, Icons.Filled.Home, label = "صفحهٔ اصلی"),
                selected = current == MenuTarget.Home,
            ) { go(MenuTarget.Home) }
            DrawerDestinationItem(
                NavDestination(MenuTarget.Explore, Icons.Filled.Explore, label = "کاوش"),
                selected = current == MenuTarget.Explore,
            ) { go(MenuTarget.Explore) }
            DrawerDestinationItem(
                NavDestination(MenuTarget.Poets, Icons.Filled.People, label = "شاعران"),
                selected = current == MenuTarget.Poets,
            ) { go(MenuTarget.Poets) }
            DrawerGroupTitle("کتابخانهٔ من")
            DrawerDestinationItem(
                NavDestination(
                    MenuTarget.Favorites,
                    Icons.Filled.FavoriteBorder,
                    Icons.Filled.Favorite,
                    "علاقه‌مندی‌ها",
                ),
                selected = current == MenuTarget.Favorites,
                badge = favoritesCount.takeIf { it > 0 }?.toPersianDigits(),
            ) { go(MenuTarget.Favorites) }
            DrawerDestinationItem(
                NavDestination(MenuTarget.Profile, Icons.Filled.AccountCircle, label = "حساب کاربری"),
                selected = current == MenuTarget.Profile,
            ) { go(MenuTarget.Profile) }
            DrawerDestinationItem(
                NavDestination(null, Icons.Filled.AutoStories, label = "تکه‌ها"),
                selected = false,
                badge = if (hasUnseenStories) "" else null,
            ) {
                if (dismissOnSelection) onCollapse()
                if (storyState.people.isNotEmpty()) {
                    val start = storyState.people
                        .indexOfFirst { storyState.isUnseen(it) }
                        .let { if (it < 0) 0 else it }
                    openStories(storyState.people, start)
                }
            }
            HorizontalDivider(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = colors.outlineVariant,
            )
            DrawerDestinationItem(
                NavDestination(MenuTarget.Settings, Icons.Filled.Settings, label = "تنظیمات"),
                selected = current == MenuTarget.Settings,
            ) { go(MenuTarget.Settings) }
        }
        // Poem actions stay reachable at the foot of the drawer.
        Box(Modifier.fillMaxWidth().padding(start = 12.dp)) {
            PoemRailActions(width = DesktopRailWidth, bottomPad = 4.dp)
        }
    }
}

@Composable
private fun MenuToggleButton(
    expanded: Boolean,
    hasUnseenStories: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        modifier = Modifier.semantics {
            stateDescription = if (expanded) "گسترده" else "جمع‌شده"
        },
        onClick = onClick,
    ) {
        val icon = @Composable {
            Icon(
                if (expanded) Icons.Filled.MenuOpen else Icons.Filled.Menu,
                contentDescription = if (expanded) "بستن ناوبری" else "باز کردن ناوبری",
            )
        }
        if (hasUnseenStories) {
            BadgedBox(badge = { Badge(Modifier.clip(CircleShape).size(8.dp)) }) { icon() }
        } else {
            icon()
        }
    }
}

@Composable
private fun RailDestinationItem(
    item: NavDestination,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(width = 56.dp, height = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(if (selected) Modifier.background(colors.secondaryContainer) else Modifier)
            .clickable(onClick = onClick)
            .semantics { contentDescription = item.label },
        contentAlignment = Alignment.Center,
    ) {
        val icon = @Composable {
            Icon(
                if (selected) item.selectedIcon else item.icon,
                contentDescription = null,
                tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        when {
            badge == null -> icon()
            badge.isEmpty() -> BadgedBox(badge = { Badge(Modifier.clip(CircleShape).size(8.dp)) }) { icon() }
            else -> BadgedBox(badge = { Badge { Text(badge) } }) { icon() }
        }
    }
}

@Composable
private fun DrawerGroupTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DrawerDestinationItem(
    item: NavDestination,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.large)
            .then(if (selected) Modifier.background(colors.secondaryContainer) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val icon = @Composable {
            Icon(
                if (selected) item.selectedIcon else item.icon,
                contentDescription = null,
                tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        if (badge != null && badge.isEmpty()) {
            BadgedBox(badge = { Badge(Modifier.clip(CircleShape).size(8.dp)) }) { icon() }
        } else {
            icon()
        }
        Text(
            item.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (!badge.isNullOrEmpty()) {
            Text(
                badge,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * The current poem's actions as a small vertical group: poet, like, share,
 * and a featured play. Download starts a single-poem offline item; when one
 * exists it is removed instead, so a parent book or poet item is never taken
 * apart from here.
 */
@Composable
private fun PoemRailActions(width: Dp, bottomPad: Dp, modifier: Modifier = Modifier) {
    val chrome = LocalPoemChromeHost.current.current ?: return
    val colors = MaterialTheme.colorScheme
    val poem = chrome.poem
    val poetKey = poem.poetKey

    Box(
        modifier
            .width(width)
            .padding(bottom = bottomPad),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer.copy(alpha = 0.92f),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                Modifier.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (poetKey != null && chrome.onOpenPoet != null) {
                    IconButton(onClick = { chrome.onOpenPoet.invoke(poetKey) }) {
                        PoetAvatar(poem.poetName, poem.poetImageUrl, 28.dp)
                    }
                }
                IconButton(onClick = chrome.onToggleSave) {
                    Icon(
                        if (chrome.isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (chrome.isSaved) "حذف از پسندیده‌ها" else "پسندیدن",
                        tint = if (chrome.isSaved) colors.error else colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = chrome.onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "هم‌رسانی", tint = colors.onSurfaceVariant)
                }
                if (poem.recitations.isNotEmpty()) {
                    FilledIconButton(
                        onClick = chrome.onPlay,
                        colors = if (chrome.isPlaying) {
                            IconButtonDefaults.filledIconButtonColors()
                        } else {
                            IconButtonDefaults.filledTonalIconButtonColors()
                        },
                    ) {
                        Icon(
                            if (chrome.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (chrome.isPlaying) "توقف خوانش" else "پخش خوانش",
                        )
                    }
                }
            }
        }
    }
}
