package net.ganjoorak.app.ui.feed

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import net.ganjoorak.app.ui.menu.HeaderScroll
import net.ganjoorak.app.ui.menu.rememberHeaderScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.data.Verse
import net.ganjoorak.app.data.account.AccountException
import net.ganjoorak.app.data.account.MAX_QUOTE_LINES
import net.ganjoorak.app.data.account.libraryKey
import net.ganjoorak.app.data.account.quoteLineIndex
import net.ganjoorak.app.data.account.quoteLines
import net.ganjoorak.app.data.local.FeedMode
import net.ganjoorak.app.platform.copyText
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.ui.components.EmptyStateIcon
import net.ganjoorak.app.ui.components.ErrorBox
import net.ganjoorak.app.ui.components.LoadingBox
import net.ganjoorak.app.ui.components.UnderlineTabs
import net.ganjoorak.app.ui.components.tabSwipe
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.poem.LineSelection
import net.ganjoorak.app.ui.poem.PoemFloatingControls
import net.ganjoorak.app.ui.poem.BeytTarget
import net.ganjoorak.app.ui.poem.VerseDetailsSheet
import net.ganjoorak.app.ui.poem.beytFor
import net.ganjoorak.app.ui.poem.copyBeyt
import net.ganjoorak.app.ui.poem.saveBeytQuote
import net.ganjoorak.app.ui.poem.PoemHeader
import net.ganjoorak.app.ui.poem.PoemSelectionBar
import net.ganjoorak.app.ui.poem.PoemSelectionChrome
import net.ganjoorak.app.ui.poem.coupletNumbers
import net.ganjoorak.app.ui.poem.poemBlocks
import net.ganjoorak.app.ui.poem.poemChromeBottomSpace
import net.ganjoorak.app.ui.poem.sideBySide
import net.ganjoorak.app.ui.share.ShareSheet
import net.ganjoorak.app.ui.theme.LocalPoemStyle
import net.ganjoorak.app.ui.theme.MotionTokens

/**
 * The home feed, as on the site: one poem per page, swipe up for the next. Above each title sit the
 * «همه / علاقه‌مندی‌ها / دنبال‌شده‌ها» switch. The last tab shows stories and posts
 * from followed users instead of poems.
 */
@Composable
fun FeedScreen(
    onOpenPoem: (PoemRef) -> Unit,
    onOpenPoet: (String) -> Unit,
    onOpenCategory: (Int) -> Unit,
    onOpenPoets: () -> Unit,
    onOpenLogin: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val graph = AppGraph.instance
    val vm = viewModel { FeedViewModel(graph.repository, graph.settings) }
    val state by vm.state.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val saved by graph.library.savedPoems.collectAsState()
    val account by graph.accounts.session.collectAsState()
    val player by graph.player.state.collectAsState()
    val recitationListHost = LocalRecitationListHost.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var shareTarget by remember { mutableStateOf<Pair<Poem, Set<Int>>?>(null) }
    var beytTarget by remember { mutableStateOf<Pair<Poem, BeytTarget>?>(null) }
    var selection by remember { mutableStateOf<LineSelection?>(null) }
    var savingQuote by remember { mutableStateOf(false) }

    val eyebrow: @Composable () -> Unit = {
        // Primary tabs, the standard switch for a few top-level feeds. Swiping between feeds sets the same mode,
        // so the indicator follows both taps and swipes; in RTL the first tab sits on the right.
        val modes = FeedMode.entries
        PrimaryTabRow(
            selectedTabIndex = modes.indexOf(settings.feedMode).coerceAtLeast(0),
            containerColor = Color.Transparent,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            modes.forEach { mode ->
                Tab(
                    selected = settings.feedMode == mode,
                    onClick = { graph.settings.setFeedMode(mode) },
                ) {
                    // Tab's own `text` slot adds 16dp each side, which clips the longest label on narrow phones.
                    Text(
                        when (mode) {
                            FeedMode.All -> "همه"
                            FeedMode.Following -> "علاقه‌مندی‌ها"
                            FeedMode.Followed -> "دنبال‌شده‌ها"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }

    var visiblePage by remember { mutableStateOf(0) }
    LaunchedEffect(state.source.mode) {
        visiblePage = 0
        selection = null
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = selection != null,
        onBackCompleted = { selection = null },
    )

    // The mode tabs and the poem's title and chips hide together while the verses scroll down.
    val headerScroll = rememberHeaderScroll()
    var eyebrowPx by remember { mutableIntStateOf(0) }
    val eyebrowDp = with(LocalDensity.current) { eyebrowPx.toDp() }
    LaunchedEffect(state.source.mode) { headerScroll.show() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars).clipToBounds()) {
        Column(Modifier.fillMaxSize()) {
        val modes = FeedMode.entries
        val modeIndex = modes.indexOf(settings.feedMode)
        Box(
            Modifier.weight(1f).fillMaxWidth().tabSwipe(
                onNext = { modes.getOrNull(modeIndex + 1)?.let(graph.settings::setFeedMode) },
                onPrevious = { modes.getOrNull(modeIndex - 1)?.let(graph.settings::setFeedMode) },
            ),
        ) {
            AnimatedContent(
                targetState = state,
                contentKey = { it.source.mode },
                modifier = Modifier.fillMaxSize(),
                label = "feedMode",
                transitionSpec = {
                    // RTL: a higher tab index sits further left, so going to a higher tab
                    // brings the new pane in from the left and pushes the old one out right.
                    val from = initialState.source.mode.ordinal
                    val to = targetState.source.mode.ordinal
                    if (to > from) {
                        (fadeIn(MotionTokens.fast()) +
                            slideInHorizontally(MotionTokens.fast()) { -it }) togetherWith
                            (fadeOut(MotionTokens.fast()) +
                                slideOutHorizontally(MotionTokens.fast()) { it })
                    } else {
                        (fadeIn(MotionTokens.fast()) +
                            slideInHorizontally(MotionTokens.fast()) { it }) togetherWith
                            (fadeOut(MotionTokens.fast()) +
                                slideOutHorizontally(MotionTokens.fast()) { -it })
                    }
                },
            ) { pane ->
                when {
                    pane.isFollowedMode -> Box(Modifier.padding(top = eyebrowDp)) {
                        FollowedFeed(
                            onOpenLogin = onOpenLogin,
                            onOpenPoem = onOpenPoem,
                        )
                    }
                    pane.isFollowingEmpty -> Box(Modifier.padding(top = eyebrowDp)) {
                        FeedEmpty(
                            title = "هنوز شاعری به علاقه‌مندی‌ها اضافه نکرده‌اید",
                            body = "شاعران را به علاقه‌مندی‌ها اضافه کنید تا خانه فقط از شعرهای آن‌ها پر شود. تب «همه» همچنان از همهٔ شاعران است.",
                            primary = "دیدن شاعران" to onOpenPoets,
                            secondary = "بازگشت به همه" to { graph.settings.setFeedMode(FeedMode.All) },
                        )
                    }
                    pane.poems.isEmpty() && pane.error != null -> Box(Modifier.padding(top = eyebrowDp)) {
                        ErrorBox(pane.error!!, onRetry = vm::retry)
                    }
                    else -> {
                        val pager = rememberPagerState(pageCount = { pane.poems.size + 1 })
                        LaunchedEffect(pane.generation) { pager.scrollToPage(0) }
                        val current = pane.poems.getOrNull(pager.currentPage)
                        LaunchedEffect(current?.ref) {
                            current?.let(graph.library::recordRead)
                            selection = null
                        }
                        LaunchedEffect(pager) {
                            snapshotFlow { pager.currentPage }.collect {
                                headerScroll.show()
                                vm.onPageVisible(it)
                                if (pane.source.mode == state.source.mode) visiblePage = it
                            }
                        }
                        VerticalPager(
                            state = pager,
                            modifier = Modifier.fillMaxSize(),
                            beyondViewportPageCount = 1,
                            // The loader's key must change with its position: with a fixed key the pager keeps the
                            // loader in view as poems are inserted before it, so the first poem never shows.
                            key = { index -> pane.poems.getOrNull(index)?.ref?.key ?: "loader-$index" },
                        ) { index ->
                            val poem = pane.poems.getOrNull(index)
                            when {
                                poem != null -> FeedPage(
                                    poem = poem,
                                    activeVerse = player.activeVerseOrder.takeIf { player.poemRef == poem.ref },
                                    onOpen = { onOpenPoem(poem.ref) },
                                    selection = selection.takeIf { current?.ref == poem.ref },
                                    onSelectVerse = { verse ->
                                        if (current?.ref == poem.ref) {
                                            val line = poem.quoteLineIndex(verse)
                                            if (line != null) selection = (selection ?: LineSelection()).toggle(line)
                                        }
                                    },
                                    audioPlaying = player.poemRef == poem.ref && player.isPlaying,
                                    onOpenBeyt = { verse -> beytTarget = poem to poem.beytFor(verse) },
                                    onSeekVerse = { verse ->
                                        if (player.poemRef == poem.ref) graph.player.seekToVerse(verse.order)
                                    },
                                    headerScroll = headerScroll,
                                    isCurrent = index == pager.currentPage,
                                    topInset = eyebrowDp,
                                )
                                pane.error != null -> Box(Modifier.padding(top = eyebrowDp)) {
                                    ErrorBox(pane.error!!, onRetry = vm::retry)
                                }
                                else -> Box(Modifier.padding(top = eyebrowDp)) { LoadingBox() }
                            }
                        }
                    }
                }
            }
        }
        }
        // The mode tabs sit on top of the page; the menu sheet opens from the pill.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = headerScroll.offset }
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { eyebrowPx = it.height }
                .padding(top = 4.dp),
        ) {
            eyebrow()
        }

        // The controls follow the incoming tab's state; the exiting tab owns its pager
        // inside AnimatedContent and never feeds the actions shown here.
        val hidePoemActions = state.isFollowedMode || state.isFollowingEmpty
        val showPoemChrome = !usesSideNavigation || !hidePoemActions
        val current = state.poems.getOrNull(visiblePage)
        val currentSelection = selection
        val selectionChrome = if (currentSelection != null && current != null && !hidePoemActions) {
            PoemSelectionChrome(
                count = currentSelection.count,
                signedIn = account.isSignedIn,
                saving = savingQuote,
                onClose = { selection = null },
                onSave = save@{
                    val range = currentSelection.range
                    if (savingQuote || range == null) return@save
                    val last = minOf(range.last, range.first + MAX_QUOTE_LINES - 1)
                    savingQuote = true
                    scope.launch {
                        try {
                            graph.accounts.api.createQuote(current.libraryKey(), range.first, last)
                            selection = null
                            val message = if (account.user?.isPublic == false) {
                                "در صفحهٔ شما گذاشته شد. نمایه‌تان خصوصی است؛ فقط خودتان آن را می‌بینید."
                            } else {
                                "در صفحهٔ شما گذاشته شد"
                            }
                            val result = snackbar.showSnackbar(message, actionLabel = "دیدن در نمایه")
                            if (result == SnackbarResult.ActionPerformed) onOpenProfile()
                        } catch (error: AccountException) {
                            if (error.status == 401) {
                                val result = snackbar.showSnackbar("برای اشتراک وارد شوید", actionLabel = "ورود")
                                if (result == SnackbarResult.ActionPerformed) onOpenLogin()
                            } else {
                                snackbar.showSnackbar(error.message?.takeIf { it.isNotBlank() } ?: "ذخیره نشد. دوباره امتحان کنید.")
                            }
                        } catch (_: Exception) {
                            snackbar.showSnackbar("ذخیره نشد. دوباره امتحان کنید.")
                        } finally {
                            savingQuote = false
                        }
                    }
                },
                onLogin = {
                    scope.launch {
                        val result = snackbar.showSnackbar("برای گذاشتن تکه در صفحهٔ خود وارد شوید", actionLabel = "ورود")
                        if (result == SnackbarResult.ActionPerformed) onOpenLogin()
                    }
                },
                onCopy = {
                    val lines = current.quoteLines().slice(currentSelection.lines.sorted())
                    val text = if (current.poetName.isNotBlank()) lines.joinToString("\n") + "\n- ${current.poetName}" else lines.joinToString("\n")
                    copyText(text)
                    selection = null
                    scope.launch { snackbar.showSnackbar("کپی شد") }
                },
                onShare = {
                    shareTarget = current to currentSelection.lines
                    selection = null
                },
            )
        } else {
            null
        }
        if (showPoemChrome) PoemFloatingControls(
            poem = current.takeUnless { hidePoemActions },
            isSaved = current != null && saved.any { it.ref == current.ref },
            isPlaying = current != null && player.poemRef == current.ref && player.isPlaying,
            onToggleSave = { current?.let(graph.library::toggleSaved) },
            onShare = { selection = LineSelection() },
            onPlay = {
                current?.let { poem -> if (player.poemRef == poem.ref) graph.player.toggle() else graph.player.play(poem) }
            },
            onPlayLongPress = {
                current?.let { poem ->
                    if (player.poemRef != poem.ref) graph.player.play(poem)
                    recitationListHost.open = true
                }
            },
            onOpenPoet = onOpenPoet,
            onOpenCategory = onOpenCategory,
            selection = selectionChrome,
        )
        if (usesSideNavigation && selectionChrome != null) {
            PoemSelectionBar(
                selectionChrome,
                Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = poemChromeBottomSpace()))
    }

    shareTarget?.let { (poem, lines) ->
        ShareSheet(poem, onDismiss = { shareTarget = null }, lines = lines)
    }

    beytTarget?.let { (beytPoem, beyt) ->
        VerseDetailsSheet(
            poem = beytPoem,
            beyt = beyt,
            onDismiss = { beytTarget = null },
            onQuote = {
                beytTarget = null
                saveBeytQuote(scope, snackbar, beytPoem, beyt, account.isSignedIn, onOpenLogin, onOpenProfile)
            },
            onCopy = {
                beytTarget = null
                copyBeyt(scope, snackbar, beytPoem, beyt)
            },
            onShareImage = {
                beytTarget = null
                shareTarget = beytPoem to beyt.quoteLineIndices
            },
        )
    }
}

@Composable
private fun FeedPage(
    poem: Poem,
    activeVerse: Int?,
    onOpen: () -> Unit,
    selection: LineSelection?,
    onSelectVerse: (Verse) -> Unit,
    audioPlaying: Boolean,
    onOpenBeyt: (Verse) -> Unit,
    onSeekVerse: (Verse) -> Unit,
    headerScroll: HeaderScroll,
    isCurrent: Boolean,
    topInset: Dp,
) {
    val style = LocalPoemStyle.current
    val numbers = remember(poem) { coupletNumbers(poem.blocks) }
    val onVerseClick: (Verse) -> Unit = { verse ->
        if (selection != null) {
            onSelectVerse(verse)
        } else if (audioPlaying) {
            onSeekVerse(verse)
        } else {
            onOpenBeyt(verse)
        }
    }
    var headerPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(isCurrent, headerPx) { if (isCurrent && headerPx > 0) headerScroll.setHeight(headerPx.toFloat()) }
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().nestedScroll(headerScroll.connection), contentAlignment = Alignment.TopCenter) {
            val sideBySide = style.sideBySide(minOf(maxWidth, 900.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 900.dp),
                contentPadding = PaddingValues(top = with(LocalDensity.current) { headerScroll.contentTop(headerPx, isCurrent).toDp() }, bottom = poemChromeBottomSpace()),
            ) {
                poemBlocks(
                    poem,
                    numbers,
                    sideBySide,
                    activeVerse,
                    onVerseClick = onVerseClick,
                    selectedLines = selection?.lines,
                    onVerseLongClick = onSelectVerse,
                )
            }
        }
        // Title, poet and book trail sit above the verses and slide away with the mode tabs.
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = if (isCurrent) headerScroll.offset else 0f }
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { headerPx = it.height }
                .padding(top = topInset)
                .clickable(onClick = onOpen),
            contentAlignment = Alignment.TopCenter,
        ) {
            PoemHeader(poem, modifier = Modifier.widthIn(max = 900.dp))
        }
    }
}

/** The site's FeedModeEmpty: the switch on top, then an icon, a message and two actions. */
@Composable
internal fun FeedEmpty(
    title: String,
    body: String,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        EmptyStateIcon(Icons.Filled.Groups)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        Spacer(Modifier.height(20.dp))
        if (primary != null) {
            Button(onClick = primary.second) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(primary.first)
            }
        }
        if (secondary != null) {
            TextButton(onClick = secondary.second) { Text(secondary.first) }
        }
    }
}
