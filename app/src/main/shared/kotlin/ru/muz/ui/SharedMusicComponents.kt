package ru.muz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.muz.settings.HomeSection

@Composable
internal fun SharedFitText(
    text: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    minFontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    textAlign: androidx.compose.ui.text.style.TextAlign? = null,
) {
    val tint = color.takeOrElse { androidx.compose.material3.LocalContentColor.current }
    val style = androidx.compose.material3.LocalTextStyle.current.merge(
        androidx.compose.ui.text.TextStyle(
            color = tint,
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            textAlign = textAlign ?: androidx.compose.ui.text.style.TextAlign.Unspecified,
        ),
    )
    androidx.compose.foundation.text.BasicText(
        text = text,
        modifier = modifier,
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        maxLines = 1,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = fontSize,
            stepSize = 0.5.sp,
        ),
    )
}

@Composable
internal fun SharedSectionTitle(value: String) {
    Text(
        value,
        fontSize = 19.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
    )
}

@Composable
internal fun SharedScreenHeader(
    title: String,
    subtitle: String? = null,
    navigation: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = if (navigation != null) 6.dp else 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.invoke()
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            SharedFitText(title, fontSize = 28.sp, minFontSize = 20.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        action?.invoke()
    }
}

@Composable
internal fun SharedWaveCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    waveIcon: @Composable () -> Unit,
    playIcon: @Composable () -> Unit,
    tune: (@Composable () -> Unit)? = null,
    cornerScale: Float = 1f,
    glass: Boolean = false,
    motion: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (glass) 28.dp else 22.dp * cornerScale)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .then(motion).clip(shape).background(if (glass) scheme.surface.copy(alpha = 0.42f) else scheme.surfaceVariant)
            .then(if (glass) Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), shape) else Modifier)
            .clickable(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(60.dp).clip(RoundedCornerShape(17.dp * cornerScale)).background(scheme.primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) { waveIcon() }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, color = scheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp),
            )
        }
        tune?.invoke()
        playIcon()
    }
}

@Composable
internal fun SharedTrackRow(
    title: String,
    subtitle: String,
    duration: String,
    current: Boolean,
    compact: Boolean,
    artwork: @Composable (Modifier) -> Unit,
    playing: @Composable () -> Unit,
    more: @Composable () -> Unit,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val artSize = (if (compact) 46.dp else 56.dp) * scale
    Row(
        Modifier.fillMaxWidth().then(modifier)
            .then(if (current) Modifier.background(scheme.primary.copy(alpha = 0.08f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = (if (compact) 5.dp else 8.dp) * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        artwork(Modifier.size(artSize))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = if (current) scheme.primary else scheme.onSurface, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                badge?.invoke()
                Text(subtitle, color = scheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (current) playing()
        else Text(duration, color = scheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
        more()
    }
}

internal fun <Track, Playlist> LazyListScope.sharedHomeSections(
    sections: List<HomeSection>,
    liked: List<Track>,
    chart: List<Track>,
    playlists: List<Playlist>,
    trackId: (Track) -> String,
    playlistId: (Playlist) -> String,
    translate: (String) -> String,
    wave: @Composable () -> Unit,
    recentTrack: @Composable (Int, Track) -> Unit,
    chartTrack: @Composable (Int, Track) -> Unit,
    playlistCard: @Composable (Playlist) -> Unit,
) {
    sections.forEach { section ->
        when (section) {
            HomeSection.WAVE -> item(key = "home-wave") { wave() }
            HomeSection.RECENT -> {
                if (liked.isNotEmpty()) item(key = "home-recent-title") {
                    SharedSectionTitle(translate("Недавно добавленное"))
                }
                itemsIndexed(liked.take(12), key = { _, track -> "recent-${trackId(track)}" }) { index, track ->
                    recentTrack(index, track)
                }
            }
            HomeSection.PLAYLISTS -> if (playlists.isNotEmpty()) {
                item(key = "home-playlists-title") {
                    SharedSectionTitle(translate("Ваши плейлисты"))
                }
                item(key = "home-playlists") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(playlists.take(20), key = { "home-pl-${playlistId(it)}" }) { playlistCard(it) }
                    }
                }
            }
            HomeSection.CHART -> {
                if (chart.isNotEmpty()) item(key = "home-chart-title") {
                    SharedSectionTitle(translate("Чарт Яндекс Музыки"))
                }
                itemsIndexed(chart.take(20), key = { _, track -> "chart-${trackId(track)}" }) { index, track ->
                    chartTrack(index, track)
                }
            }
        }
    }
}

@Composable
internal fun SharedCompactPlayerBody(
    title: String,
    artist: String,
    progress: Float?,
    artwork: @Composable (Modifier) -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    titleModifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        artwork(Modifier.size(48.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, modifier = titleModifier, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, color = scheme.onSurfaceVariant, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        buttons()
    }
    if (progress != null) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(2.dp).clip(RoundedCornerShape(1.dp))
                .background(scheme.onSurface.copy(alpha = 0.14f)),
        ) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(scheme.primary))
        }
        Box(Modifier.height(4.dp))
    }
}
