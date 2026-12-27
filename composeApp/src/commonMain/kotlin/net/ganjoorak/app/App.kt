package net.ganjoorak.app

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import net.ganjoorak.app.data.DailyPoemPicker
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.platform.currentTimeMillis
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.platform.refreshDailyPoemWidget
import net.ganjoorak.app.data.account.StoryPerson
import net.ganjoorak.app.data.local.FeedMode
import net.ganjoorak.app.ui.auth.AuthScreen
import net.ganjoorak.app.ui.components.AdaptiveSheet
import net.ganjoorak.app.ui.components.LocalNavSharedTransitionScope
import net.ganjoorak.app.ui.components.LocalWindowWidthSizeClass
import net.ganjoorak.app.ui.components.WindowWidthSizeClass
import net.ganjoorak.app.ui.poets.PoetsListDetail
import net.ganjoorak.app.ui.components.AppActions
import net.ganjoorak.app.ui.components.LocalAppActions
import net.ganjoorak.app.ui.components.WindowSizeClassProvider
import net.ganjoorak.app.ui.explore.ExploreScreen
import net.ganjoorak.app.ui.feed.FeedScreen
import net.ganjoorak.app.ui.menu.AppLayoutChrome
import net.ganjoorak.app.ui.menu.AppMenu
import net.ganjoorak.app.ui.menu.nowPlayingStripVisible
import net.ganjoorak.app.ui.menu.BottomBarHideState
import net.ganjoorak.app.ui.menu.FeedPoetsSheet
import net.ganjoorak.app.ui.menu.LocalBottomBarHideState
import net.ganjoorak.app.ui.menu.LocalPersistentNavPadding
import net.ganjoorak.app.ui.menu.MenuTarget
import net.ganjoorak.app.ui.menu.persistentBottomReserve
import net.ganjoorak.app.ui.menu.rememberBottomBarScrollBehavior
import net.ganjoorak.app.ui.navigation.PredictiveBackTransitions
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.player.RecitationListHost
import net.ganjoorak.app.ui.poem.LocalPoemChromeHost
import net.ganjoorak.app.ui.poem.PoemChromeHost
import net.ganjoorak.app.ui.poem.PoemScreen
import net.ganjoorak.app.ui.poets.CategoryScreen
import net.ganjoorak.app.ui.poets.PoetScreen
import net.ganjoorak.app.ui.poets.OfflineDownloadsScreen
import net.ganjoorak.app.ui.poets.PoetsScreen
import net.ganjoorak.app.ui.profile.ProfileScreen
import net.ganjoorak.app.ui.saved.FavoritesScreen
import net.ganjoorak.app.ui.saved.FavoritesSection
import net.ganjoorak.app.ui.search.SearchScreen
import net.ganjoorak.app.ui.settings.SettingsScreen
import net.ganjoorak.app.ui.stories.StoryViewer
import net.ganjoorak.app.ui.theme.GanjoorakTheme
import net.ganjoorak.app.ui.update.UpdateSheetContent
import net.ganjoorak.app.ui.update.showPrompt

/** Root composable shared by every platform. */
@Composable
fun App() {
    val graph = AppGraph.instance
    val settings by graph.settings.settings.collectAsState()
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory(httpClient = { AppGraph.instance.imageHttp })) }
            .crossfade(true)
            .build()
    }
    GanjoorakTheme(settings) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WindowSizeClassProvider {
                AppShell()
            }
        }
    }
}

/**
 * Shared shell: the back stack and the overflow menu sheet (opened from the
 * menu button of the bottom pill). On phone the single floating pill
 * ([net.ganjoorak.app.ui.menu.AppPill]) is the whole bottom chrome and the
 * menu sheet holds every destination. Persistent chrome is provided by
 * [AppLayoutChrome], which is the phone shell on Android and the desktop
 * rail overlay in desktopMain.
 */
@Composable
private fun AppShell() {
    val graph = AppGraph.instance
    val backStack = rememberNavBackStack(appNavConfiguration, FeedRoute)
    val current = backStack.lastOrNull() as? AppRoute
    var pickingPoets by rememberSaveable { mutableStateOf(false) }
    var storyViewer by remember { mutableStateOf<Pair<List<StoryPerson>, Int>?>(null) }
    val storyState by graph.stories.state.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val poemChromeHost = remember { PoemChromeHost() }
    val recitationListHost = remember { RecitationListHost() }

    // Hide-on-scroll for the phone bottom stack (Twine's bottom bar, Hadi
    // 2026-11-29): the stack slides down on scroll down and returns on
    // scroll up, with Twine's fling-decay + snap settle. While a recitation
    // is playing the pill never hides (Twine's `canScroll` gate), so the
    // player stays reachable — and the moment playback starts the pill
    // animates back to fully shown, exactly like Twine's `LaunchedEffect`
    // on `hasActiveTrack`. The feed is a pager: paging forward is a scroll
    // down, which would hide the pill for good, so it never hides there; it
    // also comes back whenever the route changes. While picking مصرع the pill
    // is the selection bar, so it stays put then too.
    val playerState by graph.player.state.collectAsState()
    val onFeed by rememberUpdatedState(current is FeedRoute)
    val selecting = poemChromeHost.current?.selection != null
    val bottomBarBehavior = rememberBottomBarScrollBehavior(canScroll = { !playerState.isActive && !onFeed && poemChromeHost.current?.selection == null })
    val bottomBarHideState = remember(bottomBarBehavior) { BottomBarHideState(bottomBarBehavior) }
    // The strip appearing grows the pill; a hide offset sized for the old height would leave it cut off.
    val stripVisible = nowPlayingStripVisible(poemChromeHost)
    LaunchedEffect(playerState.isActive, current, selecting, stripVisible) {
        if (bottomBarBehavior.state.heightOffset != 0f) {
            animate(initialValue = bottomBarBehavior.state.heightOffset, targetValue = 0f) { value, _ ->
                bottomBarBehavior.state.heightOffset = value
            }
        }
    }

    // A `ganjoorak://login?code=` link from the website's /app-login: the login
    // screen exchanges the code, so bring it up wherever the user is.
    val pendingAppLogin by PendingAppLogin.code.collectAsState()
    LaunchedEffect(pendingAppLogin) {
        if (pendingAppLogin != null && current !is LoginRoute) backStack.open(LoginRoute(false), singleTop = true)
    }

    // A widget / notification tap opens its poem, whether the app was cold or already running.
    val pendingPoem by PendingDeepLink.poemRef.collectAsState()
    LaunchedEffect(pendingPoem) {
        pendingPoem?.let { ref ->
            PendingDeepLink.consume()
            backStack.open(ref.route())
        }
    }

    // The stored poem of the day is picked once (here, or by the daily worker) and
    // shared by the widget and the notification; re-pick when the day or the
    // poet choice changes, then push the new poem to the widget.
    LaunchedEffect(settings.dailyPoemMode, settings.dailyPoetKey) {
        DailyPoemPicker.refreshIfNeeded(
            fetchRandom = { key -> graph.repository.randomPoem(key) },
            settings = graph.settings.settings.value,
            stored = graph.dailyPoem.dailyPoem.value,
            onPicked = graph.dailyPoem::set,
            nowMillis = currentTimeMillis(),
        )
        refreshDailyPoemWidget()
    }

    // In-app auto-update from GitHub releases (Hadi 2026-11-29): at most once
    // a day, quiet unless a newer version is available.
    val updateState by graph.updater.state.collectAsState()
    LaunchedEffect(Unit) { graph.updater.check() }

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val goTo: (AppRoute) -> Unit = { route -> backStack.switchTo(route) }
    val openSearch = { backStack.open(SearchRoute, singleTop = true) }
    val selectMenu: (MenuTarget) -> Unit = { target ->
        when (target) {
            MenuTarget.Search -> openSearch()
            MenuTarget.Home -> goTo(FeedRoute)
            MenuTarget.Explore -> goTo(ExploreRoute)
            MenuTarget.Poets -> goTo(PoetsRoute)
            MenuTarget.Favorites -> if (current !is SavedRoute && current !is FollowingRoute) goTo(SavedRoute)
            MenuTarget.Profile -> goTo(ProfileRoute)
            MenuTarget.Settings -> goTo(SettingsRoute)
            MenuTarget.OfflineDownloads -> backStack.open(OfflineDownloadsRoute, singleTop = true)
        }
    }
    val actions = AppActions(
        openMenu = { menuOpen = true },
        openSearch = openSearch,
        openStories = { people, index -> storyViewer = people to index },
    )

    CompositionLocalProvider(
        LocalAppActions provides actions,
        LocalPoemChromeHost provides poemChromeHost,
        LocalRecitationListHost provides recitationListHost,
        LocalBottomBarHideState provides bottomBarHideState,
        LocalPersistentNavPadding provides PaddingValues(
            bottom = if (usesSideNavigation) 0.dp else persistentBottomReserve(nowPlayingStripVisible(poemChromeHost)),
        ),
    ) {
        AppLayoutChrome(
            current = current?.menuTarget(),
            favoritesCount = settings.followedPoets.size,
            hasUnseenStories = storyState.hasUnseen,
            onSelect = selectMenu,
            onOpenSearch = openSearch,
            onOpenPoem = { backStack.open(it.route()) },
            navContent = {
                // One shared-transition scope around the NavDisplay, so a poet portrait or a poem
                // title can travel between destinations (see navSharedElement).
                SharedTransitionLayout(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalNavSharedTransitionScope provides this) {
                        AppNavDisplay(backStack, onEditFollowing = { pickingPoets = true })
                    }
                }
            },
        )

        if (menuOpen) {
            AdaptiveSheet(
                onDismissRequest = { menuOpen = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                AppMenu(
                    current = current?.menuTarget(),
                    onSelect = { target ->
                        menuOpen = false
                        selectMenu(target)
                    },
                    onClose = { menuOpen = false },
                    stories = storyState.people,
                    isUnseen = storyState::isUnseen,
                    onOpenStory = { index ->
                        menuOpen = false
                        storyViewer = storyState.people to index
                    },
                )
            }
        }

        if (updateState.showPrompt) {
            AdaptiveSheet(onDismissRequest = { graph.updater.dismiss() }) {
                UpdateSheetContent(state = updateState, manager = graph.updater)
            }
        }

        LaunchedEffect(Unit) { graph.stories.refresh() }
    }

    if (pickingPoets) FeedPoetsSheet(onDismiss = { pickingPoets = false })

    val viewer = storyViewer
    if (viewer != null) {
        StoryViewer(
            people = viewer.first,
            startIndex = viewer.second,
            seen = storyState.seen,
            onSeen = { username, quoteId -> graph.stories.markSeen(username, quoteId) },
            onClose = { storyViewer = null },
            onOpenPoem = { ref ->
                storyViewer = null
                backStack.open(ref.route())
            },
        )
    }
}

@Composable
private fun AppNavDisplay(backStack: MutableList<NavKey>, onEditFollowing: () -> Unit) {
    val graph = AppGraph.instance
    val openPoem: (PoemRef) -> Unit = { backStack.open(it.route()) }
    val openPoet: (String) -> Unit = { backStack.open(PoetRoute(it)) }
    val openCategory: (Int) -> Unit = { backStack.open(CategoryRoute(it)) }
    val back: () -> Unit = { if (!backStack.pop()) backStack.switchTo(FeedRoute) }
    val home: () -> Unit = { backStack.switchTo(FeedRoute) }
    val route = backStack.lastOrNull() as? AppRoute
    val tabBack: (() -> Unit)? = if (route != null && route.isPrimaryDestination() && backStack.size <= 2) null else back

    val backState = PredictiveBackTransitions.rememberState()
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            remember(backStack) { PredictiveBackTransitions.entryDecorator(backState, backStack) },
        ),
        // The spec's initial/target are Scenes; Scene.key is the NavKey, so sibling tab
        // changes between two primary destinations (switchTo replaces the top route)
        // can take the softer shared-axis instead of the hierarchical push. Real pops
        // never reach this lambda; they use the specs below, which stay untouched.
        transitionSpec = {
            val from = initialState.key
            val to = targetState.key
            if (from is AppRoute && to is AppRoute && from.isPrimaryDestination() && to.isPrimaryDestination()) {
                val fromIndex = from.menuTarget()?.ordinal ?: 0
                val toIndex = to.menuTarget()?.ordinal ?: 0
                PredictiveBackTransitions.sibling(forward = toIndex >= fromIndex)
            } else {
                PredictiveBackTransitions.push()
            }
        },
        popTransitionSpec = { PredictiveBackTransitions.pop() },
        predictivePopTransitionSpec = { swipeEdge -> PredictiveBackTransitions.predictivePop(swipeEdge) },
        entryProvider = entryProvider {
            entry<FeedRoute> {
                FeedScreen(
                    onOpenPoem = openPoem,
                    onOpenPoet = openPoet,
                    onOpenCategory = openCategory,
                    onOpenPoets = { backStack.open(PoetsRoute) },
                    onOpenLogin = { backStack.open(LoginRoute(false), singleTop = true) },
                    onOpenProfile = { backStack.open(ProfileRoute, singleTop = true) },
                )
            }
            entry<ExploreRoute> { ExploreScreen(onBack = tabBack, onOpenPoem = openPoem, onOpenPoet = openPoet) }
            entry<PoetsRoute> {
                val openDownloads = { backStack.open(OfflineDownloadsRoute, singleTop = true) }
                if (LocalWindowWidthSizeClass.current == WindowWidthSizeClass.Expanded) {
                    PoetsListDetail(
                        onBack = tabBack,
                        onOpenDownloads = openDownloads,
                        onOpenPoem = openPoem,
                        onOpenCategory = openCategory,
                    )
                } else {
                    PoetsScreen(onBack = tabBack, onOpenPoet = openPoet, onOpenDownloads = openDownloads)
                }
            }
            entry<OfflineDownloadsRoute> {
                OfflineDownloadsScreen(onBack = back, onOpenPoet = openPoet, onOpenCategory = openCategory)
            }
            entry<SearchRoute> { SearchScreen(onBack = back, onOpenPoem = openPoem, onOpenPoet = openPoet) }
            entry<SavedRoute> {
                FavoritesScreen(
                    initialSection = FavoritesSection.Poems,
                    onBack = tabBack,
                    onOpenPoem = openPoem,
                    onOpenPoet = openPoet,
                    onOpenFeed = home,
                    onOpenPoets = { backStack.open(PoetsRoute) },
                    onEditFollowing = onEditFollowing,
                    onReadFavorites = {
                        graph.settings.setFeedMode(FeedMode.Following)
                        home()
                    },
                )
            }
            entry<FollowingRoute> {
                FavoritesScreen(
                    initialSection = FavoritesSection.Poets,
                    onBack = tabBack,
                    onOpenPoem = openPoem,
                    onOpenPoet = openPoet,
                    onOpenFeed = home,
                    onOpenPoets = { backStack.open(PoetsRoute) },
                    onEditFollowing = onEditFollowing,
                    onReadFavorites = {
                        graph.settings.setFeedMode(FeedMode.Following)
                        home()
                    },
                )
            }
            entry<ProfileRoute> {
                ProfileScreen(
                    onBack = tabBack,
                    onOpenPoem = openPoem,
                    onOpenSaved = { backStack.open(SavedRoute) },
                    onOpenFollowing = { backStack.open(FollowingRoute) },
                    onOpenSettings = { backStack.open(SettingsRoute) },
                    onOpenLogin = { signup -> backStack.open(LoginRoute(signup), singleTop = true) },
                )
            }
            entry<LoginRoute> { route ->
                AuthScreen(
                    startSignup = route.signup,
                    onBack = back,
                    onSignedIn = {
                        if (!backStack.pop()) backStack.switchTo(ProfileRoute)
                        else if (backStack.lastOrNull() != ProfileRoute) backStack.switchTo(ProfileRoute)
                    },
                )
            }
            entry<SettingsRoute> { SettingsScreen(onBack = back) }
            entry<PoemRoute> { route ->
                PoemScreen(
                    ref = route.ref,
                    onBack = back,
                    // Stepping through next/previous replaces the current poem instead of growing the stack.
                    onOpenPoem = { ref -> backStack.replaceTop(ref.route()) },
                    onOpenPoet = openPoet,
                    onOpenCategory = openCategory,
                    onOpenLogin = { backStack.open(LoginRoute(false), singleTop = true) },
                    onOpenProfile = { backStack.open(ProfileRoute, singleTop = true) },
                )
            }
            entry<PoetRoute> { route ->
                PoetScreen(
                    poetKey = route.key,
                    onBack = back,
                    onOpenPoem = openPoem,
                    onOpenCategory = openCategory,
                )
            }
            entry<CategoryRoute> { route ->
                CategoryScreen(
                    categoryId = route.id,
                    onBack = back,
                    onOpenPoem = openPoem,
                    onOpenPoet = openPoet,
                    onOpenCategory = openCategory,
                )
            }
        },
    )
}
