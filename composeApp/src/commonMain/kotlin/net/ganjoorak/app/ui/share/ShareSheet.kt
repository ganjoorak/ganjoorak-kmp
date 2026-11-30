package net.ganjoorak.app.ui.share

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.account.quoteLines
import net.ganjoorak.app.data.local.PoemFont
import net.ganjoorak.app.platform.copyText
import net.ganjoorak.app.platform.encodePng
import net.ganjoorak.app.platform.shareImage
import net.ganjoorak.app.ui.components.AdaptiveSheet
import net.ganjoorak.app.ui.components.SegmentedSwitch
import net.ganjoorak.app.ui.components.TopicChip
import net.ganjoorak.app.ui.theme.MotionTokens
import net.ganjoorak.app.ui.theme.fontFamilyFor
import net.ganjoorak.app.ui.theme.fontLabel
import net.ganjoorak.app.util.toPersianDigits

/** Fonts offered for share images, as on the website. */
private val SHARE_FONTS = listOf(PoemFont.Vazirmatn, PoemFont.Samim, PoemFont.Gandom, PoemFont.Parastoo, PoemFont.Sahel)

private enum class ShareAction { Link, Text, Image }

/**
 * The poem share sheet: a compact preview at the image's true 4:5 ratio, the
 * style choices (template swatches, layout, font) under it, and the share
 * actions in a bar pinned to the bottom. [lines] are the مصرع picked in the
 * poem viewer (Spotify-lyrics style); without them (the feed) the sheet shows
 * its own verse list to pick from.
 */
@Composable
fun ShareSheet(poem: Poem, onDismiss: () -> Unit, lines: Set<Int>? = null) {
    val settings by AppGraph.instance.settings.settings.collectAsState()
    val allLines = remember(poem) { poem.quoteLines() }
    val showPicker = lines == null
    var selected by remember(poem, lines) {
        mutableStateOf(lines ?: allLines.indices.take(4).toSet())
    }
    var theme by remember { mutableStateOf(ShareTheme.Night) }
    var layout by remember { mutableStateOf(ShareLayout.Single) }
    var font by remember { mutableStateOf(settings.poemFont.takeIf { it in SHARE_FONTS } ?: PoemFont.Vazirmatn) }
    var done by remember { mutableStateOf<ShareAction?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val families = SHARE_FONTS.associateWith { fontFamilyFor(it) }
    val resolver = LocalFontFamilyResolver.current
    val measurer = remember(resolver) { shareTextMeasurer(resolver) }
    val selectedLines = selected.sorted().mapNotNull { allLines.getOrNull(it) }
    val image = remember(selectedLines, theme, layout, families.getValue(font)) {
        if (selectedLines.isEmpty()) null else renderShareImage(measurer, poem.title, poem.poetName, selectedLines, theme, families.getValue(font), layout)
    }
    val shareText = (selectedLines + listOf("", "${poem.title} - ${poem.poetName}", poem.shareUrl)).joinToString("\n").trim()
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(done) {
        if (done != null) {
            delay(1400)
            done = null
        }
    }

    AdaptiveSheet(onDismissRequest = onDismiss) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("اشتراک شعر", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${poem.title} • ${poem.poetName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "بستن")
            }
        }

        LazyColumn(
            Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        ) {
            item(key = "preview") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .height(PREVIEW_HEIGHT)
                            .aspectRatio(SHARE_IMAGE_WIDTH / SHARE_IMAGE_HEIGHT.toFloat(), matchHeightConstraintsFirst = true)
                            .clip(MaterialTheme.shapes.large)
                            .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.large)
                            .background(colors.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (image != null) {
                            Image(
                                image,
                                contentDescription = "پیش‌نمایش تصویر اشتراک شعر",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                Text("مصرعی انتخاب نشده", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item(key = "style") {
                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShareTheme.entries.forEach { option ->
                                ThemeSwatch(option, selected = option == theme, onClick = { theme = option })
                            }
                        }
                        SegmentedSwitch(
                            options = ShareLayout.entries,
                            selected = layout,
                            label = { it.label },
                            onSelect = { layout = it },
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SHARE_FONTS.forEach { option ->
                            TopicChip(
                                label = fontLabel(option),
                                active = option == font,
                                onClick = { font = option },
                                textStyle = TextStyle(fontFamily = families.getValue(option)),
                            )
                        }
                    }
                }
            }
            if (showPicker) item(key = "select") {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${selected.size.toPersianDigits()} مصرع از ${allLines.size.toPersianDigits()}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    val all = selected.size == allLines.size && allLines.isNotEmpty()
                    TextButton(onClick = { selected = if (all) emptySet() else allLines.indices.toSet() }) {
                        Text(if (all) "لغو انتخاب همه" else "انتخاب همه")
                    }
                }
            }
            if (showPicker) itemsIndexed(allLines, key = { index, _ -> "l$index" }) { index, line ->
                VerseRow(
                    line = line,
                    selected = index in selected,
                    fontFamily = families.getValue(font),
                    onClick = { selected = if (index in selected) selected - index else selected + index },
                )
            }
        }

        Column(Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 12.dp)) {
            message?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val png = image?.let(::encodePng) ?: return@Button
                        message = shareImage(png, "ganjoorak-${poem.id}.png")
                        done = ShareAction.Image
                    },
                    enabled = image != null,
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    ActionLabel(done == ShareAction.Image, Icons.Filled.Share, "اشتراک تصویر")
                }
                ShareIconAction(done == ShareAction.Text, Icons.Filled.ContentCopy, "کپی متن", enabled = selectedLines.isNotEmpty()) {
                    copyText(shareText)
                    done = ShareAction.Text
                }
                ShareIconAction(done == ShareAction.Link, Icons.Filled.Link, "کپی لینک") {
                    copyText(poem.shareUrl)
                    done = ShareAction.Link
                }
            }
        }
    }
}

private val PREVIEW_HEIGHT = 300.dp

/** A template choice drawn in the template's own colours, so the swatch is the preview. */
@Composable
private fun ThemeSwatch(theme: ShareTheme, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring by animateColorAsState(if (selected) colors.primary else colors.outlineVariant, MotionTokens.fast())
    val shape = MaterialTheme.shapes.medium
    Box(
        Modifier
            .size(width = 44.dp, height = 52.dp)
            .border(if (selected) 2.dp else 1.dp, ring, shape)
            .padding(if (selected) 4.dp else 0.dp)
            .clip(if (selected) MaterialTheme.shapes.small else shape)
            .background(theme.background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = theme.label },
        contentAlignment = Alignment.Center,
    ) {
        Text("شعر", style = MaterialTheme.typography.labelMedium, color = theme.title)
    }
}

@Composable
private fun VerseRow(line: String, selected: Boolean, fontFamily: FontFamily, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) colors.secondaryContainer else Color.Transparent, MotionTokens.fast())
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .then(if (selected) Modifier.background(colors.primary) else Modifier.border(1.5.dp, colors.outline, CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onPrimary)
        }
        Text(
            line,
            style = TextStyle(fontFamily = fontFamily, fontSize = 16.sp),
            color = colors.onSurface,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShareIconAction(done: Boolean, icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp)) {
        Icon(if (done) Icons.Filled.Check else icon, contentDescription = label)
    }
}

@Composable
private fun ActionLabel(done: Boolean, icon: ImageVector, label: String) {
    Icon(if (done) Icons.Filled.Check else icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Text(label, modifier = Modifier.padding(start = 8.dp))
}
