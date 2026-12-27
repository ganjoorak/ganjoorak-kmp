package net.ganjoorak.app.ui.poets

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.graphicsLayer
import net.ganjoorak.app.ui.theme.MotionTokens
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import coil3.Image
import net.ganjoorak.app.ui.theme.dominantColor
import net.ganjoorak.app.ui.theme.portraitContainerColor
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.GanjoorException
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.PoemSummary
import net.ganjoorak.app.data.PoetDetail
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.platform.shareText
import net.ganjoorak.app.ui.components.AppPage
import net.ganjoorak.app.ui.components.TonalIcon
import net.ganjoorak.app.ui.components.AppRow
import net.ganjoorak.app.ui.components.AppCard
import net.ganjoorak.app.ui.components.ErrorBox
import net.ganjoorak.app.ui.components.Loadable
import net.ganjoorak.app.ui.components.LoadingBox
import net.ganjoorak.app.ui.components.LoadingSkeleton
import net.ganjoorak.app.ui.components.PoetAvatar
import net.ganjoorak.app.ui.components.SectionLabel
import net.ganjoorak.app.ui.components.rememberLoader
import androidx.compose.ui.graphics.Color
import net.ganjoorak.app.ui.theme.SeededTheme
import net.ganjoorak.app.ui.theme.portraitSeedColor
import androidx.compose.runtime.LaunchedEffect
import net.ganjoorak.app.util.hijriLifespan
import net.ganjoorak.app.util.toPersianDigits

/** The site's poet profile: portrait, facts, «علاقه‌مندم», then the poet's books and poems. */
@Composable
fun PoetScreen(
    poetKey: String,
    onBack: (() -> Unit)?,
    onOpenPoem: (PoemRef) -> Unit,
    onOpenCategory: (Int) -> Unit,
) {
    val graph = AppGraph.instance
    val loader = rememberLoader("poet-$poetKey") { graph.repository.poet(poetKey) }
    val state by loader.state.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var loadingRandom by remember { mutableStateOf(false) }
    var randomError by remember { mutableStateOf<String?>(null) }
    var downloadSheetOpen by remember { mutableStateOf(false) }
    val detail = (state as? Loadable.Ready)?.value
    var seed by remember { mutableStateOf<Color?>(null) }

    SeededTheme(seed.takeIf { settings.poetSeedColor }) {
    AppPage(
        title = detail?.poet?.name ?: "شاعر",
        onBack = onBack,
        actions = {
            if (detail != null) {
                PoetDownloadOpener(detail, onOpen = { downloadSheetOpen = true })
                IconButton(onClick = { shareText("${detail.poet.name}\n${poetUrl(detail)}", detail.poet.name) }) {
                    Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری")
                }
            }
        },
        headerExtra = detail?.let { d ->
            @Composable {
                PoetHero(
                    detail = d,
                    followed = settings.followedPoets.any { it.key == d.poet.key },
                    onToggleFollow = { graph.settings.toggleFollow(d.poet.key, d.poet.name, d.poet.slug) },
                    loadingRandom = loadingRandom,
                    randomError = randomError,
                    onPortraitSeed = { seed = it },
                    onRandom = {
                        loadingRandom = true
                        randomError = null
                        scope.launch {
                            try {
                                onOpenPoem(graph.repository.randomPoem(d.poet.key).ref)
                            } catch (e: GanjoorException) {
                                randomError = e.message
                            } finally {
                                loadingRandom = false
                            }
                        }
                    },
                )
            }
        },
    ) {
        when (val s = state) {
            is Loadable.Loading -> item { LoadingBox(Modifier.height(240.dp), LoadingSkeleton.List) }
            is Loadable.Error -> item { ErrorBox(s.message, onRetry = loader::reload, modifier = Modifier.height(320.dp)) }
            is Loadable.Ready -> {
                bookShelfItems(
                    s.value.root.children,
                    author = s.value.poet.nickname?.takeIf { it.isNotBlank() } ?: s.value.poet.name,
                    onOpenCategory,
                    coveringPoetId = "poet:${s.value.poet.key}",
                    onDownloadBook = { category ->
                        graph.downloads.downloadBook(category.id, category.title, s.value.poet.name)
                    },
                )
                poemItems(s.value.root.poems, onOpenPoem)
            }
        }
    }
    if (downloadSheetOpen && detail != null) {
        PoetDownloadSheet(detail, onDismiss = { downloadSheetOpen = false })
    }
    }
}

@Composable
private fun PoetDownloadOpener(detail: PoetDetail, onOpen: () -> Unit) {
    val downloads = AppGraph.instance.downloads
    val items by downloads.items.collectAsState()
    val active by downloads.active.collectAsState()
    val queuedIds by downloads.queuedIds.collectAsState()
    val poetId = "poet:${detail.poet.key}"
    val books = poetDownloadBooks(detail)
    val views = books.map { offlineUnitView("book:${it.id}", items, active, poetId) }
    val poetView = offlineUnitView(poetId, items, active)
    val busy = poetView.phase == OfflineUnitPhase.Busy || views.any { it.phase == OfflineUnitPhase.Busy }
    val saved = books.isNotEmpty() && views.all { it.phase == OfflineUnitPhase.Saved || it.phase == OfflineUnitPhase.Covered } ||
        (books.isEmpty() && (poetView.phase == OfflineUnitPhase.Saved || poetView.phase == OfflineUnitPhase.Covered))
    val queued = !busy && !saved && books.any { "book:${it.id}" in queuedIds }
    val busyViews = listOf(poetView).filter { it.phase == OfflineUnitPhase.Busy } + views.filter { it.phase == OfflineUnitPhase.Busy }
    val hasKnownProgress = busyViews.any { it.percent > 0 }
    val glyphKind = when {
        saved && !busy -> DownloadGlyphKind.Done
        queued || (busy && !hasKnownProgress) -> DownloadGlyphKind.Indeterminate
        busy -> DownloadGlyphKind.Determinate
        views.any { it.phase == OfflineUnitPhase.Partial } -> DownloadGlyphKind.Determinate
        else -> DownloadGlyphKind.Idle
    }
    val progress = when {
        busy && hasKnownProgress ->
            (busyViews.map { it.percent }.filter { it > 0 }.average().toFloat() / 100f).coerceIn(0f, 0.99f)
        views.any { it.phase == OfflineUnitPhase.Partial } ->
            (views.map { v ->
                when (v.phase) {
                    OfflineUnitPhase.Partial -> v.percent
                    OfflineUnitPhase.Saved, OfflineUnitPhase.Covered -> 100
                    else -> 0
                }
            }.average().toFloat() / 100f).coerceIn(0f, 0.99f)
        else -> 0f
    }
    val label = when {
        saved && !busy -> "ذخیره شده برای آفلاین"
        queued -> "در صف دانلود"
        busy -> "در حال ذخیره برای آفلاین"
        else -> "دانلود برای آفلاین"
    }
    IconButton(onClick = onOpen) {
        DownloadGlyph(
            kind = glyphKind,
            progress = progress,
            modifier = Modifier.size(22.dp),
            idleIcon = Icons.Outlined.Cloud,
            doneIcon = Icons.Filled.CloudDone,
            contentDescription = label,
        )
    }
}

private fun poetUrl(detail: PoetDetail): String = when (detail.poet.source) {
    PoetSource.Ganjoor -> "https://ganjoorak.ir/${detail.poet.slug}"
    PoetSource.Echolalia -> "https://ganjoorak.ir/echolalia/${detail.poet.slug}"
    PoetSource.Local -> "https://ganjoorak.ir/${detail.poet.slug}"
}

/** The site's poet card: identity, a row of stats, follow and random poem, then the bio. */
@Composable
private fun PoetHero(
    detail: PoetDetail,
    followed: Boolean,
    onToggleFollow: () -> Unit,
    loadingRandom: Boolean,
    randomError: String?,
    onRandom: () -> Unit,
    onPortraitSeed: (Color?) -> Unit,
) {
    val poet = detail.poet
    val colors = MaterialTheme.colorScheme
    // Second colour source (plan §2.2): the portrait's dominant colour, blended
    // lightly over the surface and contrast- and hue-gated (no green/olive).
    // Null until the portrait loads, on desktop, or when a gate fails — the
    // hero stays neutral then.
    var portraitImage by remember(poet.imageUrl) { mutableStateOf<Image?>(null) }
    LaunchedEffect(portraitImage) {
        onPortraitSeed(portraitImage?.let { dominantColor(it) }?.let(::portraitSeedColor))
    }
    val portraitContainer = remember(portraitImage, colors) {
        portraitImage?.let { dominantColor(it) }?.let { portraitContainerColor(it, colors) }
    }
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PoetAvatar(poet.name, poet.imageUrl, 88.dp, onImageLoaded = { portraitImage = it }, sharedKey = poet.key)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(poet.nickname ?: poet.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    poet.nickname?.takeIf { it != poet.name }?.let {
                        Text(poet.name, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    val meta = listOfNotNull(hijriLifespan(poet.birthYear, poet.deathYear), poet.birthPlace ?: poet.deathPlace)
                    if (meta.isNotEmpty()) {
                        Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            val stats = listOfNotNull(
                detail.root.children.size.takeIf { it > 0 }?.let { "مجموعه" to it.toPersianDigits() },
                detail.root.poems.size.takeIf { it > 0 }?.let { "شعر" to it.toPersianDigits() },
            )
            if (stats.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.forEach { (label, value) ->
                        Column(
                            Modifier.weight(1f).clip(MaterialTheme.shapes.medium).background(portraitContainer ?: colors.surfaceContainerHigh).padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer)
                            Text(value, style = MaterialTheme.typography.titleLarge, color = colors.onPrimaryContainer)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val actionPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                Button(
                    onClick = onToggleFollow,
                    colors = if (followed) {
                        ButtonDefaults.buttonColors(
                            containerColor = portraitContainer ?: colors.secondaryContainer,
                            contentColor = colors.onSecondaryContainer,
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    contentPadding = actionPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(if (followed) Icons.Filled.Check else Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (followed) "مورد علاقه" else "علاقه‌مندم",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onRandom,
                    enabled = !loadingRandom,
                    contentPadding = actionPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    if (loadingRandom) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("شعر تصادفی", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (randomError != null) {
                Text(randomError, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            poet.description?.trim()?.takeIf { it.isNotEmpty() }?.let { Bio(it) }
        }
    }
}

@Composable
private fun Bio(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val long = text.length > 220
    Column(Modifier.animateContentSize()) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Justify,
            maxLines = if (long && !expanded) 4 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
        )
        if (long) {
            Text(
                if (expanded) "کمتر" else "بیشتر",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { expanded = !expanded }.padding(vertical = 6.dp),
            )
        }
    }
}

fun LazyListScope.categoryItems(
    categories: List<CategoryRef>,
    onOpenCategory: (Int) -> Unit,
    coveringPoetId: String? = null,
    onDownloadBook: ((CategoryRef) -> Unit)? = null,
) {
    if (categories.isEmpty()) return
    item(key = "cats-title") { SectionLabel("مجموعه‌ها") }
    items(categories, key = { "c${it.id}" }) { category ->
        AppRow(
            title = category.title,
            leading = { TonalIcon(Icons.AutoMirrored.Filled.MenuBook) },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onDownloadBook != null) {
                        OfflineUnitButton(
                            itemId = "book:${category.id}",
                            coveringPoetId = coveringPoetId,
                            start = { onDownloadBook(category) },
                            compact = true,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                }
            },
            onClick = { onOpenCategory(category.id) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The poet's books as tonal cards: two across on a phone, three on wider windows. */
fun LazyListScope.bookShelfItems(
    categories: List<CategoryRef>,
    author: String,
    onOpenCategory: (Int) -> Unit,
    coveringPoetId: String? = null,
    onDownloadBook: ((CategoryRef) -> Unit)? = null,
) {
    if (categories.isEmpty()) return
    item(key = "cats-title") { SectionLabel("مجموعه‌ها") }
    item(key = "cats-shelf") {
        BoxWithConstraints(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
            val columns = if (maxWidth < 560.dp) 2 else 3
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                categories.withIndex().chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (index, category) ->
                            BookCard(
                                category,
                                author,
                                index,
                                onClick = { onOpenCategory(category.id) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                download = onDownloadBook?.let {
                                    {
                                        OfflineUnitButton(
                                            itemId = "book:${category.id}",
                                            coveringPoetId = coveringPoetId,
                                            start = { it(category) },
                                            compact = true,
                                        )
                                    }
                                },
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** One motif per book, picked by id so a shelf has a little variety and a book keeps its own. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val BookMotifs = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Flower,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.SoftBurst,
    MaterialShapes.Sunny,
    MaterialShapes.Puffy,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BookCard(
    category: CategoryRef,
    author: String,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    download: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, MotionTokens.fast(), label = "bookCardPress")
    // Pressing rounds the card off toward a pill, like a pebble being pressed.
    val corner by animateDpAsState(if (pressed) 40.dp else 28.dp, MotionTokens.fast(), label = "bookCardCorner")
    val motifColor = when ((category.id and Int.MAX_VALUE) % 3) {
        0 -> colors.primaryContainer
        1 -> colors.surfaceContainerHighest
        else -> colors.outlineVariant.copy(alpha = 0.5f)
    }
    val motif = BookMotifs[(category.id and Int.MAX_VALUE) % BookMotifs.size].toShape()
    // The entrance staggers by position and plays once per card.
    val enter = remember(category.id) { Animatable(0f) }
    LaunchedEffect(category.id) {
        delay((index % 8) * 55L)
        enter.animateTo(1f, MotionTokens.slow())
    }
    Surface(
        onClick = onClick,
        interactionSource = source,
        modifier = modifier.graphicsLayer {
            val e = enter.value
            alpha = e.coerceIn(0f, 1f)
            translationY = (1f - e) * 24.dp.toPx()
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(topStart = corner, topEnd = 14.dp, bottomEnd = corner, bottomStart = 14.dp),
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
    ) {
        Box(Modifier.heightIn(min = 176.dp)) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-14).dp, y = (-14).dp)
                    .size(104.dp)
                    .graphicsLayer { rotationZ = (category.id % 7) * 9f }
                    .clip(motif)
                    .background(motifColor),
            )
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { download?.invoke() }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 16.dp, bottom = 18.dp)) {
                Text(
                    category.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    author,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

fun LazyListScope.poemItems(poems: List<PoemSummary>, onOpenPoem: (PoemRef) -> Unit) {
    if (poems.isEmpty()) return
    item(key = "poems-title") { SectionLabel("شعرها") }
    items(poems, key = { "p${it.ref.key}" }) { poem ->
        AppRow(
            title = poem.title,
            meta = poem.excerpt,
            onClick = { onOpenPoem(poem.ref) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
