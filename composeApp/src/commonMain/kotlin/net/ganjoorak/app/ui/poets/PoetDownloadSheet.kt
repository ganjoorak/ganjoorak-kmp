package net.ganjoorak.app.ui.poets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.Category
import net.ganjoorak.app.data.PoetDetail
import net.ganjoorak.app.data.offline.BookDownloadRequest
import net.ganjoorak.app.data.offline.collectCategoryIds
import net.ganjoorak.app.data.offline.sizeOf
import net.ganjoorak.app.ui.components.AdaptiveSheet
import net.ganjoorak.app.util.toPersianDigits

const val LOOSE_POEMS_BOOK_ID = -1
const val LOOSE_POEMS_TITLE = "سایر اشعار"

data class PoetBookDownload(val id: Int, val title: String)

fun poetDownloadBooks(detail: PoetDetail): List<PoetBookDownload> {
    val books = detail.root.children.map { PoetBookDownload(it.id, it.title) }
    return if (detail.root.poems.isNotEmpty()) {
        books + PoetBookDownload(LOOSE_POEMS_BOOK_ID, LOOSE_POEMS_TITLE)
    } else {
        books
    }
}

/** The poet-page download sheet: one filling chip per book, plus «دانلود همه». */
@Composable
fun PoetDownloadSheet(detail: PoetDetail, onDismiss: () -> Unit) {
    val graph = AppGraph.instance
    val downloads = graph.downloads
    val items by downloads.items.collectAsState()
    val active by downloads.active.collectAsState()
    val queueActive by downloads.queueActive.collectAsState()
    val queuedIds by downloads.queuedIds.collectAsState()
    val poetId = "poet:${detail.poet.key}"
    val poetName = detail.poet.nickname?.takeIf { it.isNotBlank() } ?: detail.poet.name
    val books = remember(detail) { poetDownloadBooks(detail) }
    var sizes by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var bookSizeBytes by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }

    LaunchedEffect(detail.poet.key) {
        val loaded = graph.dataSizes.load()
        sizes = loaded
        if (loaded.isEmpty() || books.isEmpty()) return@LaunchedEffect
        val next = LinkedHashMap<Int, Long>()
        for (book in books) {
            val bytes = bookGzipSize(graph.repository, loaded, detail, book) ?: continue
            next[book.id] = bytes
            bookSizeBytes = next.toMap()
        }
    }

    AdaptiveSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 8.dp)) {
            Text("دانلود کتاب‌ها", style = MaterialTheme.typography.titleLarge)
            Text(
                "هر کتاب $poetName را جداگانه برای آفلاین ذخیره کنید، یا همه را یک‌جا دانلود کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }
        if (books.isEmpty()) {
            Text(
                "مجموعه‌ای برای این شاعر ثبت نشده است.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            val views = books.associate { book ->
                book.id to offlineUnitView("book:${book.id}", items, active, poetId)
            }
            val unsaved = books.filter { book ->
                val phase = views.getValue(book.id).phase
                phase != OfflineUnitPhase.Saved && phase != OfflineUnitPhase.Busy && phase != OfflineUnitPhase.Covered
            }
            if (unsaved.isNotEmpty()) {
                FilledTonalButton(
                    onClick = {
                        downloads.downloadBooksSequentially(
                            unsaved.map { book -> book.toRequest(detail) },
                            poetName,
                        )
                    },
                    enabled = !queueActive,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Text("دانلود همه")
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(books, key = { it.id }) { book ->
                    val view = views.getValue(book.id)
                    val queued = "book:${book.id}" in queuedIds && view.phase == OfflineUnitPhase.Idle
                    BookDownloadChip(
                        title = book.title,
                        sizeLabel = bookSizeBytes[book.id]?.let { persianByteSize(it) },
                        view = view,
                        queued = queued,
                        onClick = {
                            when (view.phase) {
                                OfflineUnitPhase.Idle -> downloads.downloadBooksSequentially(
                                    listOf(book.toRequest(detail)),
                                    poetName,
                                )
                                OfflineUnitPhase.Partial -> downloads.resume("book:${book.id}")
                                OfflineUnitPhase.Saved -> downloads.remove("book:${book.id}")
                                OfflineUnitPhase.Busy, OfflineUnitPhase.Covered -> Unit
                            }
                        },
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text("بستن")
        }
    }
}

private fun PoetBookDownload.toRequest(detail: PoetDetail): BookDownloadRequest = BookDownloadRequest(
    categoryId = id,
    title = title,
    resolve = {
        if (id == LOOSE_POEMS_BOOK_ID) {
            loosePoemsCategory(detail)
        } else {
            AppGraph.instance.repository.category(id)
        }
    },
)

private fun loosePoemsCategory(detail: PoetDetail): Category = detail.root.copy(
    id = LOOSE_POEMS_BOOK_ID,
    title = LOOSE_POEMS_TITLE,
    children = emptyList(),
    poems = detail.root.poems,
)

private suspend fun bookGzipSize(
    repository: net.ganjoorak.app.data.PoemRepository,
    sizes: Map<Int, Long>,
    detail: PoetDetail,
    book: PoetBookDownload,
): Long? {
    if (book.id == LOOSE_POEMS_BOOK_ID) return sizeOf(sizes, listOf(detail.root.id))
    val category = runCatching { repository.category(book.id) }.getOrNull() ?: return sizeOf(sizes, listOf(book.id))
    return sizeOf(sizes, collectCategoryIds(repository, category))
}

@Composable
private fun BookDownloadChip(
    title: String,
    sizeLabel: String?,
    view: OfflineUnitView,
    queued: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val enabled = view.phase != OfflineUnitPhase.Busy && view.phase != OfflineUnitPhase.Covered && !queued
    val status = chipStatus(view, sizeLabel, queued)
    val shape = RoundedCornerShape(50)
    val glyphKind = when {
        view.phase == OfflineUnitPhase.Saved || view.phase == OfflineUnitPhase.Covered -> DownloadGlyphKind.Done
        queued || (view.phase == OfflineUnitPhase.Busy && view.percent <= 0) -> DownloadGlyphKind.Indeterminate
        view.phase == OfflineUnitPhase.Busy || view.phase == OfflineUnitPhase.Partial -> DownloadGlyphKind.Determinate
        else -> DownloadGlyphKind.Idle
    }
    val showLinear = view.phase == OfflineUnitPhase.Busy || view.phase == OfflineUnitPhase.Partial
    val linearProgress = when {
        view.phase == OfflineUnitPhase.Busy && view.percent <= 0 -> null
        showLinear -> (view.percent / 100f).coerceIn(0f, 0.99f)
        else -> null
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DownloadGlyph(
                kind = glyphKind,
                progress = view.percent / 100f,
                modifier = Modifier.size(22.dp),
                idleIcon = Icons.Outlined.Cloud,
                doneIcon = Icons.Filled.CloudDone,
                determinateIcon = Icons.Filled.CloudDownload,
                useCircularForDeterminate = false,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                doneTint = colors.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (status != null) {
                    Text(
                        status,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (view.phase == OfflineUnitPhase.Saved) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "حذف دانلود",
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
        if (showLinear) {
            DownloadLinearProgress(
                progress = linearProgress,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }
        }
    }
}

private fun chipStatus(view: OfflineUnitView, sizeLabel: String?, queued: Boolean): String? {
    if (queued && view.phase == OfflineUnitPhase.Idle) {
        return if (sizeLabel.isNullOrEmpty()) "در صف" else "در صف · $sizeLabel"
    }
    return when (view.phase) {
    OfflineUnitPhase.Busy -> {
        val percent = "${view.percent.toPersianDigits()}٪"
        if (sizeLabel.isNullOrEmpty()) "در حال دریافت $percent" else "$percent · $sizeLabel"
    }
    OfflineUnitPhase.Partial -> {
        val base = "ناقص · ${view.percent.toPersianDigits()}٪"
        if (sizeLabel.isNullOrEmpty()) base else "$base · $sizeLabel"
    }
    OfflineUnitPhase.Saved, OfflineUnitPhase.Covered ->
        if (sizeLabel.isNullOrEmpty()) "ذخیره شده" else "ذخیره شده · $sizeLabel"
    OfflineUnitPhase.Idle -> sizeLabel
    }
}
