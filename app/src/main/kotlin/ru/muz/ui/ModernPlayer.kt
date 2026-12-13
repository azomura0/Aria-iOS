package ru.muz.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import ru.muz.player.PlayerState
import ru.muz.theme.ColorMath

@Composable
internal fun LyricsTrackStrip(
    state: PlayerState,
    liked: Boolean,
    onCover: () -> Unit,
    onArtist: () -> Unit,
    onLike: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerCrossfade(
            state.coverUrl,
            Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = tr("Обложка"), onClick = onCover),
        ) { url -> Artwork(url, Modifier.fillMaxSize(), 10.dp) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            androidx.compose.material3.Text(state.title, modifier = Modifier.trackMarquee(), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            androidx.compose.material3.Text(
                state.artist,
                color = SoftText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onArtist),
            )
        }
        IconButton(onClick = onLike) {
            Icon(
                if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (liked) "Убрать из «Мне нравится»" else "Мне нравится",
                tint = if (liked) PlayerAccent else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun ModernLyricsDock(
    state: PlayerState,
    label: String,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCover: () -> Unit,
    onQueue: () -> Unit,
    lyricsActive: Boolean = true,
    onLyrics: () -> Unit = {},
    onShuffle: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    accentControls: Boolean = false,
    backdrop: GlassBackdrop? = null,
) {
    SharedModernLyricsDock(state, label, onPlayPause, onPrevious, onNext, onSeek, onCover, onQueue,
        lyricsActive, onLyrics, onShuffle, onRepeat, accentControls,
        glass = if (backdrop != null) { { modifier, shape -> modifier.glass(backdrop, shape, corner = 32.dp) } } else null)
}

@Composable
internal fun DockOverlay(visible: Boolean, modifier: Modifier, onShow: () -> Unit, scrim: Boolean = true, content: @Composable () -> Unit) {
    val duration = playerTransitionDuration(460)
    Box(modifier.fillMaxWidth()) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = androidx.compose.animation.slideInVertically(tween(duration, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 2 } +
                androidx.compose.animation.fadeIn(tween(duration)),
            exit = androidx.compose.animation.slideOutVertically(tween(duration, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 2 } +
                androidx.compose.animation.fadeOut(tween(duration)),
        ) {
            Box(
                Modifier.fillMaxWidth().then(
                    if (scrim) Modifier.background(
                        Brush.verticalGradient(listOf(Color.Transparent, AppBackground.copy(alpha = 0.55f), AppBackground.copy(alpha = 0.78f))),
                    ) else Modifier,
                ).padding(top = 28.dp),
            ) { content() }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = !visible,
            enter = androidx.compose.animation.fadeIn(tween(duration)),
            exit = androidx.compose.animation.fadeOut(tween(duration / 2)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = tr("Открыть текст песни"), onClick = onShow), contentAlignment = Alignment.Center) {
                Box(Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)))
            }
        }
    }
}
