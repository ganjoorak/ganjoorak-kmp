package net.ganjoorak.app.ui.poem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import net.ganjoorak.app.ui.menu.rememberHeaderScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import net.ganjoorak.app.ui.components.FloatingIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.account.quoteLines
import net.ganjoorak.app.data.account.quoteLineIndex
import net.ganjoorak.app.data.account.libraryKey
import net.ganjoorak.app.data.account.MAX_QUOTE_LINES
import net.ganjoorak.app.data.account.AccountException
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.data.Verse
import net.ganjoorak.app.platform.copyText
import net.ganjoorak.app.player.PlayerController
import net.ganjoorak.app.ui.components.AmbientBlurredBackdrop
import net.ganjoorak.app.ui.components.ErrorBox
import net.ganjoorak.app.ui.components.Loadable
import net.ganjoorak.app.ui.components.LoadingBox
import net.ganjoorak.app.ui.components.rememberLoader
import net.ganjoorak.app.ui.player.LocalRecitationListHost
import net.ganjoorak.app.ui.share.ShareSheet
import net.ganjoorak.app.platform.usesSideNavigation
import net.ganjoorak.app.ui.theme.LocalPoemStyle

@Composable
fun PoemScreen(
    ref: PoemRef,
    onBack: () -> Unit,
    onOpenPoem: (PoemRef) -> Unit,
    onOpenPoet: (String) -> Unit,
    onOpenCategory: (Int) -> Unit,
    onOpenLogin: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val graph = AppGraph.instance
    val loader = rememberLoader("poem-${ref.key}") { graph.repository.poem(ref) }
    var sharing by remember { mutableStateOf(false) }
    var shareLines by remember { mutableStateOf<Set<Int>?>(null) }
    var selection by remember(ref) { mutableStateOf<LineSelection?>(null) }
    var savingQuote by remember { mutableStateOf(false) }
    var beytTarget by remember { mutableStateOf<Pair<Poem, BeytTarget>?>(null) }
    val state by loader.state.collectAsState()
    val saved by graph.library.savedPoems.collectAsState()
    val account by graph.accounts.session.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val poem = (state as? Loadable.Ready)?.value
    LaunchedEffect(poem?.ref) { poem?.let(graph.library::recordRead) }

    val player by graph.player.state.collectAsState()
    val recitationListHost = LocalRecitationListHost.current
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val s = state) {
            is Loadable.Loading -> LoadingBox()
            is Loadable.Error -> ErrorBox(s.message, onRetry = loader::reload)
            is Loadable.Ready -> PoemReader(
                poem = s.value,
                player = graph.player,
                onOpenPoem = onOpenPoem,
                selection = selection,
                onOpenBeyt = { verse -> s.value.let { beytTarget = it to it.beytFor(verse) } },
                onSelectVerse = { verse ->
                    val index = s.value.quoteLineIndex(verse)
                    if (index != null) {
                        selection = (selection ?: LineSelection()).toggle(index)
                    }
                },
            )
        }

        FloatingIconButton(
            Icons.AutoMirrored.Filled.ArrowBack,
            "بازگشت",
            onBack,
            modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.statusBars).padding(12.dp),
        )
        Box(Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(12.dp)) {
            if (poem != null) {
                var menu by remember { mutableStateOf(false) }
                Box {
                    FloatingIconButton(Icons.Filled.MoreVert, "بیشتر", { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("کپی متن شعر") },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = {
                                menu = false
                                copyText(poem.shareText())
                                scope.launch { snackbar.showSnackbar("متن شعر کپی شد") }
                            },
                        )
                        if (poem.link.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text(if (poem.source == PoetSource.Ganjoor) "دیدن در گنجور" else "مشاهدهٔ منبع") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    uriHandler.openUri(poem.link)
                                },
                            )
                        }
                    }
                }
            }
        }

        val currentSelection = selection
        val selectionChrome = if (currentSelection != null && poem != null) {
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
                            graph.accounts.api.createQuote(poem.libraryKey(), range.first, last)
                            selection = null
                            val message = if (account.user?.isPublic == false) {
                                "در صفحهٔ شما گذاشته شد. نمایه‌تان خصوصی است؛ فقط خودتان آن را می‌بینید."
                            } else {
                                "در صفحهٔ شما گذاشته شد"
                            }
                            val result = snackbar.showSnackbar(message, actionLabel = "دیدن در نمایه")
                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) onOpenProfile()
                        } catch (error: AccountException) {
                            if (error.status == 401) {
                                val result = snackbar.showSnackbar("برای اشتراک وارد شوید", actionLabel = "ورود")
                                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) onOpenLogin()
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
                        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) onOpenLogin()
                    }
                },
                onCopy = {
                    val lines = poem.quoteLines().slice(currentSelection.lines.sorted())
                    val text = if (poem.poetName.isNotBlank()) lines.joinToString("\n") + "\n— ${poem.poetName}" else lines.joinToString("\n")
                    copyText(text)
                    selection = null
                    scope.launch { snackbar.showSnackbar("کپی شد") }
                },
                onShare = {
                    shareLines = currentSelection.lines
                    selection = null
                    sharing = true
                },
            )
        } else {
            null
        }
        PoemFloatingControls(
            poem = poem,
            isSaved = poem != null && saved.any { it.ref == poem.ref },
            isPlaying = poem != null && player.poemRef == poem.ref && player.isPlaying,
            onToggleSave = { poem?.let(graph.library::toggleSaved) },
            onShare = { selection = LineSelection() },
            onPlay = { poem?.let { p -> if (player.poemRef == p.ref) graph.player.toggle() else graph.player.play(p) } },
            onPlayLongPress = {
                poem?.let { p ->
                    if (player.poemRef != p.ref) graph.player.play(p)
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
    if (sharing && poem != null) ShareSheet(poem, onDismiss = { sharing = false; shareLines = null }, lines = shareLines)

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
                shareLines = beyt.quoteLineIndices; sharing = true
            },
        )
    }
}

@Composable
private fun PoemReader(
    poem: Poem,
    player: PlayerController,
    onOpenPoem: (PoemRef) -> Unit,
    selection: LineSelection?,
    onSelectVerse: (Verse) -> Unit,
    onOpenBeyt: (Verse) -> Unit,
) {
    val style = LocalPoemStyle.current
    val playerState by player.state.collectAsState()
    val isCurrent = playerState.poemRef == poem.ref
    val activeVerse = playerState.activeVerseOrder.takeIf { isCurrent }
    val numbers = remember(poem) { coupletNumbers(poem.blocks) }
    val listState = rememberLazyListState()
    val blocksStart = 0
    val onVerseClick: (Verse) -> Unit = { verse ->
        if (selection != null) {
            onSelectVerse(verse)
        } else if (isCurrent && playerState.isPlaying) {
            player.seekToVerse(verse.order)
        } else {
            onOpenBeyt(verse)
        }
    }

    if (style.autoScroll) FollowActiveVerse(poem, activeVerse, listState, blocksStart)

    // The title and the poet / book chips under it hide on scroll down and return on scroll up.
    val headerScroll = rememberHeaderScroll()
    var headerPx by remember { mutableIntStateOf(0) }
    val pageColor = MaterialTheme.colorScheme.background
    BoxWithConstraints(Modifier.fillMaxSize().nestedScroll(headerScroll.connection), contentAlignment = Alignment.TopCenter) {
        val sideBySide = style.sideBySide(minOf(maxWidth, 900.dp))
        // Twine-style ambient header: the poet's portrait, blurred and faded
        // into the background behind the title area. It fades out as the
        // verses scroll up so the text never sits on the image.
        val backdropAlpha = remember(listState) {
            derivedStateOf {
                val scrolled = listState.firstVisibleItemIndex * 400 + listState.firstVisibleItemScrollOffset
                (1f - scrolled / 600f).coerceIn(0f, 1f)
            }
        }
        AmbientBlurredBackdrop(
            imageUrl = poem.poetImageUrl,
            modifier = Modifier.align(Alignment.TopCenter),
            alpha = backdropAlpha.value,
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().widthIn(max = 900.dp),
            contentPadding = PaddingValues(top = with(LocalDensity.current) { headerScroll.contentTop(headerPx).toDp() }, bottom = poemChromeBottomSpace()),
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
            if (poem.previousId != null || poem.nextId != null) item(key = "nav") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val previous = poem.previousId
                    val next = poem.nextId
                    OutlinedButton(onClick = { previous?.let { onOpenPoem(PoemRef(PoetSource.Ganjoor, it)) } }, enabled = previous != null) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("شعر پیشین", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(onClick = { next?.let { onOpenPoem(PoemRef(PoetSource.Ganjoor, it)) } }, enabled = next != null) {
                        Text("شعر بعدی", modifier = Modifier.padding(end = 6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).align(Alignment.TopCenter).background(pageColor))
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = headerScroll.offset }
                .background(pageColor)
                .onSizeChanged {
                    headerPx = it.height
                    headerScroll.setHeight(it.height.toFloat())
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 48.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            PoemHeader(
                poem,
                modifier = Modifier.widthIn(max = 900.dp),
            )
        }
    }
}

@Composable
private fun FollowActiveVerse(poem: Poem, activeVerse: Int?, listState: LazyListState, blocksStart: Int) {
    LaunchedEffect(activeVerse) {
        val order = activeVerse ?: return@LaunchedEffect
        val blockIndex = poem.blocks.indexOfFirst { block -> block.verses.any { it.order == order } }
        if (blockIndex < 0) return@LaunchedEffect
        val target = blocksStart + blockIndex
        val layout = listState.layoutInfo
        val visible = layout.visibleItemsInfo.firstOrNull { it.index == target }
        val viewport = layout.viewportEndOffset - layout.viewportStartOffset
        val comfortable = visible != null && visible.offset > viewport / 6 && visible.offset + visible.size < viewport * 5 / 6
        if (!comfortable) listState.animateScrollToItem(target, scrollOffset = -viewport / 3)
    }
}
