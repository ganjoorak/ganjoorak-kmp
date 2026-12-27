package net.ganjoorak.app.ui.share

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.clickable
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

/** Fonts offered for share images, as on the website. */
private val SHARE_FONTS = listOf(PoemFont.Vazirmatn, PoemFont.Samim, PoemFont.Gandom, PoemFont.Parastoo, PoemFont.Sahel)

private enum class ShareAction { Link, Text, Image }

/**
 * The poem share sheet: a compact preview at the image's true 4:5 ratio, the
 * style choices (template swatches, layout, font) under it, and the share
 * actions in a bar pinned to the bottom. The مصرع are picked in the poem
 * viewer (Spotify-lyrics style), never here: [lines] are those indices, and
 * without them (the feed) the card takes the poem's opening lines.
 */
@Composable
fun ShareSheet(poem: Poem, onDismiss: () -> Unit, lines: Set<Int>? = null) {
    val settings by AppGraph.instance.settings.settings.collectAsState()
    val allLines = remember(poem) { poem.quoteLines() }
    val selected = lines ?: allLines.indices.take(4).toSet()
    var theme by remember { mutableStateOf(ShareTheme.Night) }
    var layout by remember { mutableStateOf(ShareLayout.Single) }
    var font by remember { mutableStateOf(settings.poemFont.takeIf { it in SHARE_FONTS } ?: PoemFont.Vazirmatn) }
    var done by remember { mutableStateOf<ShareAction?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var enlarged by remember { mutableStateOf(false) }

    val families = SHARE_FONTS.associateWith { fontFamilyFor(it) }
    val resolver = LocalFontFamilyResolver.current
    val measurer = remember(resolver) { shareTextMeasurer(resolver) }
    val selectedLines = selected.sorted().mapNotNull { allLines.getOrNull(it) }
    val image = remember(selectedLines, theme, layout, families.getValue(font)) {
        if (selectedLines.isEmpty()) null else renderShareImage(measurer, poem.title, poem.poetName, selectedLines, theme, families.getValue(font), layout)
    }
    val shareText = (selectedLines + listOf("", "${poem.title} - ${poem.poetName}", poem.shareUrl)).joinToString("\n").trim()
    val colors = MaterialTheme.colorScheme
    val onShareImage: () -> Unit = {
        image?.let(::encodePng)?.let { png ->
            message = shareImage(png, "ganjoorak-${poem.id}.png")
            done = ShareAction.Image
        }
    }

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
                            .background(colors.surfaceContainer)
                            .clickable(enabled = image != null, onClickLabel = "نمایش بزرگ") { enlarged = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (image != null) {
                            Image(
                                image,
                                contentDescription = "پیش‌نمایش تصویر اشتراک شعر",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Icon(
                                Icons.Filled.OpenInFull,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(6.dp)
                                    .size(16.dp),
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
                    onClick = onShareImage,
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
    val enlargedImage = image
    if (enlarged && enlargedImage != null) {
        ShareImageViewer(enlargedImage, done = done == ShareAction.Image, onShare = onShareImage, onDismiss = { enlarged = false })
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

/** The share image full-screen over a dark backdrop; a tap anywhere outside the buttons closes it. */
@Composable
private fun ShareImageViewer(image: ImageBitmap, done: Boolean, onShare: () -> Unit, onDismiss: () -> Unit) {
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AnimatedVisibility(appear, enter = fadeIn(MotionTokens.fast()) + scaleIn(initialScale = 0.92f)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Image(
                    image,
                    contentDescription = "تصویر اشتراک شعر",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 24.dp, end = 24.dp, top = 72.dp, bottom = 104.dp)
                        .aspectRatio(SHARE_IMAGE_WIDTH / SHARE_IMAGE_HEIGHT.toFloat(), matchHeightConstraintsFirst = true)
                        .clip(MaterialTheme.shapes.large)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), MaterialTheme.shapes.large),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color.White)
                }
                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp).height(52.dp),
                ) {
                    ActionLabel(done, Icons.Filled.Share, "اشتراک تصویر")
                }
            }
        }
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
