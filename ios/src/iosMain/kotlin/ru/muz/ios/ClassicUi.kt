package ru.muz.ios

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.muz.text.tracksLabel
import ru.muz.theme.AppPalette
import org.jetbrains.skia.Image as SkiaImage

internal fun classicDarkScheme(): ColorScheme {
    val p = AppPalette.generate(0xFFFFD33D.toInt(), dark = true)
    fun c(value: Int) = Color(value)
    return darkColorScheme(
        primary = c(p.primary), onPrimary = c(p.onPrimary),
        primaryContainer = c(p.primaryContainer), onPrimaryContainer = c(p.onPrimaryContainer),
        inversePrimary = c(p.inversePrimary),
        secondary = c(p.secondary), onSecondary = c(p.onSecondary),
        secondaryContainer = c(p.secondaryContainer), onSecondaryContainer = c(p.onSecondaryContainer),
        tertiary = c(p.tertiary), onTertiary = c(p.onTertiary),
        tertiaryContainer = c(p.tertiaryContainer), onTertiaryContainer = c(p.onTertiaryContainer),
        background = c(p.background), onBackground = c(p.onBackground),
        surface = c(p.surface), onSurface = c(p.onSurface),
        surfaceVariant = c(p.surfaceVariant), onSurfaceVariant = c(p.onSurfaceVariant),
        surfaceTint = c(p.surfaceTint), inverseSurface = c(p.inverseSurface), inverseOnSurface = c(p.inverseOnSurface),
        error = c(p.error), onError = c(p.onError), errorContainer = c(p.errorContainer), onErrorContainer = c(p.onErrorContainer),
        outline = c(p.outline), outlineVariant = c(p.outlineVariant),
        surfaceBright = c(p.surfaceBright), surfaceDim = c(p.surfaceDim),
        surfaceContainer = c(p.surfaceContainer), surfaceContainerHigh = c(p.surfaceContainerHigh),
        surfaceContainerHighest = c(p.surfaceContainerHighest), surfaceContainerLow = c(p.surfaceContainerLow),
        surfaceContainerLowest = c(p.surfaceContainerLowest),
    )
}

@Composable
internal fun AriaHeader(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            Text(title, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

@Composable
internal fun AriaSection(title: String) {
    Text(title, Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
        fontSize = 20.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun WaveCard(count: Int, onPlay: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp)).background(scheme.surfaceVariant)
            .clickable(onClick = onPlay).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(17.dp)).background(scheme.primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center) {
            WaveGlyph(Modifier.size(32.dp), scheme.primary)
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text("Моя волна", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                if (count > 0) "${tracksLabel(count)} по вашему вкусу" else "Персональный поток по вашей истории",
                Modifier.padding(top = 3.dp), color = scheme.onSurfaceVariant, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.PlayArrow, "Слушать", Modifier.size(30.dp), tint = scheme.primary)
    }
}

@Composable
private fun WaveGlyph(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        listOf(0.25f, 0.52f, 0.88f, 0.64f, 0.32f).forEachIndexed { index, height ->
            val x = size.width * (index + 1) / 6f
            val half = size.height * height / 2f
            drawLine(color, Offset(x, center.y - half), Offset(x, center.y + half), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

private val imageCache = LinkedHashMap<String, ImageBitmap>()

@Composable
internal fun AriaArtwork(cover: String?, modifier: Modifier, corner: Dp, pixels: Int) {
    val url = remember(cover, pixels) { cover?.replace("600x600", "${pixels}x$pixels") }
    val image by produceState<ImageBitmap?>(null, url) {
        value = url?.let { imageCache[it] }
        if (url != null && value == null) {
            try {
                val bytes = artworkBytes(url)
                value = withContext(Dispatchers.Default) { SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap() }
                value?.let {
                    if (imageCache.size >= 24) imageCache.remove(imageCache.keys.first())
                    imageCache[url] = it
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Leave the artwork placeholder if the service has no usable image.
            }
        }
    }
    Box(modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        val bitmap = image
        if (bitmap == null) WaveGlyph(Modifier.fillMaxSize(0.36f), MaterialTheme.colorScheme.onSurfaceVariant)
        else Image(bitmap, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun AriaTrackRow(track: Track, current: Boolean, compact: Boolean, onPlay: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(if (current) scheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onPlay).padding(horizontal = 20.dp, vertical = if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AriaArtwork(track.cover, Modifier.size(if (compact) 46.dp else 56.dp), 11.dp, 200)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = if (current) scheme.primary else scheme.onSurface,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(track.artist, track.album).joinToString(" • "), color = scheme.onSurfaceVariant,
                fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (current) WaveGlyph(Modifier.size(18.dp, 16.dp), scheme.primary)
        else Text(formatTime(track.duration), color = scheme.onSurfaceVariant, fontSize = 12.sp)
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Ещё", tint = scheme.onSurfaceVariant) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Воспроизвести") }, onClick = { menu = false; onPlay() })
            }
        }
    }
}

@Composable
internal fun AriaPlaylistCard(playlist: Playlist, onOpen: () -> Unit) {
    Column(Modifier.width(154.dp).clickable(onClick = onOpen)) {
        AriaArtwork(playlist.cover, Modifier.size(154.dp), 18.dp, 300)
        Text(playlist.title, Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun AriaTabs(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Главная", "Коллекция", "Поиск")
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.Favorite, Icons.Rounded.Search)
    val scheme = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().background(scheme.surfaceContainer).height(72.dp)) {
        val tabWidth = maxWidth / labels.size
        val pillX by animateDpAsState(tabWidth * selected + (tabWidth - 56.dp) / 2, label = "tab")
        Box(Modifier.offset(x = pillX, y = 10.dp).size(56.dp, 32.dp).clip(CircleShape).background(scheme.secondaryContainer))
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val selectedTab = selected == index
                val color = if (selectedTab) scheme.primary else scheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).fillMaxHeight().selectable(selectedTab, role = Role.Tab) { onSelect(index) }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                        Icon(icons[index], contentDescription = null, Modifier.size(24.dp), tint = color)
                    }
                    Text(label, Modifier.padding(top = 3.dp), color = color, fontSize = 12.sp,
                        fontWeight = if (selectedTab) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
internal fun AriaMiniPlayer(track: Track, position: Double, playing: Boolean, onOpen: () -> Unit,
                            onToggle: () -> Unit, onNext: () -> Unit, hasNext: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerHighest)
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AriaArtwork(track.cover, Modifier.size(48.dp), 10.dp, 200)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(track.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = scheme.onSurfaceVariant, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            AriaPlayButton(playing, Modifier.size(48.dp), onToggle)
            SkipButton(true, hasNext, onNext)
        }
        val progress = if (track.duration > 0) (position / track.duration).toFloat().coerceIn(0f, 1f) else 0f
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(2.dp).clip(CircleShape)
            .background(scheme.onSurface.copy(alpha = 0.14f))) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(scheme.primary))
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
internal fun AriaPlayButton(playing: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(onClick = onToggle, modifier = modifier,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)) {
        if (playing) {
            val ink = LocalContentColor.current
            Canvas(Modifier.size(24.dp)) {
                drawRect(ink, Offset(size.width * 0.23f, size.height * 0.17f), Size(size.width * 0.19f, size.height * 0.66f))
                drawRect(ink, Offset(size.width * 0.58f, size.height * 0.17f), Size(size.width * 0.19f, size.height * 0.66f))
            }
        } else Icon(Icons.Rounded.PlayArrow, "Воспроизвести", Modifier.size(28.dp))
    }
}

@Composable
internal fun SkipButton(forward: Boolean, enabled: Boolean, onSkip: () -> Unit) {
    IconButton(onClick = onSkip, enabled = enabled) {
        val color = LocalContentColor.current
        Canvas(Modifier.size(22.dp)) {
            val points = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * if (forward) 0.17f else 0.83f, size.height * 0.15f)
                lineTo(size.width * if (forward) 0.70f else 0.30f, size.height * 0.5f)
                lineTo(size.width * if (forward) 0.17f else 0.83f, size.height * 0.85f)
                close()
            }
            drawPath(points, color)
            drawRect(color, Offset(size.width * if (forward) 0.71f else 0.19f, size.height * 0.15f),
                Size(size.width * 0.10f, size.height * 0.70f))
        }
    }
}

internal fun formatTime(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
@Composable
internal fun LoginArtwork() {
    androidx.compose.ui.viewinterop.UIKitView(
        factory = {
            platform.UIKit.UIImageView().apply {
                image = platform.UIKit.UIImage.imageNamed("AriaLogin")
                contentMode = platform.UIKit.UIViewContentMode.UIViewContentModeScaleAspectFit
            }
        },
        modifier = Modifier.size(84.dp),
    )
}
