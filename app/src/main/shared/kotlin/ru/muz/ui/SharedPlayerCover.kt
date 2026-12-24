package ru.muz.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import ru.muz.player.PlayerState
import ru.muz.settings.AppSettings
import ru.muz.settings.PlayerLayout

@Composable
internal fun SharedCoverLayout(
    settings: AppSettings,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    details: @Composable () -> Unit,
    cover: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().padding(bottom = bottomInset)) {
        val scrollable = maxHeight < 360.dp || LocalDensity.current.fontScale > 1.3f
        Column(
            Modifier.fillMaxSize().then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp),
        ) {
            if (settings.privateSession) {
                Text(
                    "Приватный режим: прослушивания не отправляются в музыкальные профили",
                    color = SoftText, fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
            if (settings.playerLayout == PlayerLayout.CONTROLS_FIRST) details()
            cover(if (scrollable) Modifier.height(180.dp) else Modifier.weight(1f))
            if (settings.playerLayout == PlayerLayout.COVER_FIRST) details()
        }
    }
}

@Composable
internal fun SharedPlayerDetailsHeader(title: String, liked: Boolean, onLike: () -> Unit, artist: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            PlayerCrossfade(title) { value ->
                Text(value, fontSize = 24.sp, lineHeight = 29.sp, letterSpacing = (-0.4).sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            artist()
        }
        IconButton(onClick = onLike) {
            Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Нравится",
                tint = if (liked) PlayerAccent else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun SharedPlayerArtwork(
    state: PlayerState,
    artworkPercent: Int,
    settingsSwipe: Boolean,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    onDoubleTap: (() -> Unit)? = null,
    showHeart: Boolean = true,
    artwork: @Composable (String?, Modifier) -> Unit,
    customArtwork: @Composable ((String?, Modifier) -> Unit)? = null,
    transition: @Composable (Modifier) -> Modifier = { it },
    video: @Composable (String?) -> Unit = {},
    loading: @Composable (Modifier) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val artworkScale by androidx.compose.animation.core.animateFloatAsState(
        if (state.isPlaying || state.playWhenReady) 1f else 0.955f,
        tween(playerTransitionDuration(420), easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "artwork-playback-scale",
    )
    var verticalDrag by remember(state.mediaId) { mutableFloatStateOf(0f) }
    var hearts by remember { mutableStateOf(0) }
    val heart = remember { androidx.compose.animation.core.Animatable(0f) }
    val heartDuration = playerTransitionDuration(700)
    LaunchedEffect(hearts) {
        if (hearts == 0) return@LaunchedEffect
        heart.snapTo(0f)
        heart.animateTo(1f, tween(heartDuration))
    }
    val doubleTap = if (onDoubleTap != null) {
        Modifier.pointerInput(state.mediaId) {
            detectTapGestures(onDoubleTap = {
                if (showHeart) hearts++
                onDoubleTap()
            })
        }
    } else Modifier
    val artworkOffset by animateDpAsState(
        targetValue = (if (reduceMotion) 0f else verticalDrag / 5f).coerceIn(-34f, 34f).dp,
        animationSpec = followFinger(verticalDrag != 0f),
        label = "artwork-vertical-swipe",
    )
    val gesture = if (settingsSwipe) {
        Modifier.pointerInput(state.mediaId) {
            detectVerticalDragGestures(
                onDragStart = { verticalDrag = 0f },
                onVerticalDrag = { change, amount -> change.consume(); verticalDrag += amount },
                onDragEnd = {
                    when {
                        verticalDrag < -48.dp.toPx() -> onSwipeUp()
                        verticalDrag > 48.dp.toPx() -> onSwipeDown()
                    }
                    verticalDrag = 0f
                },
                onDragCancel = { verticalDrag = 0f },
            )
        }
    } else Modifier
    val radius = when (LocalAppStyle.current) {
        ru.muz.settings.AppStyle.GLASS -> 32.dp
        ru.muz.settings.AppStyle.MATERIAL_YOU -> 44.dp
        ru.muz.settings.AppStyle.MINIMAL -> 6.dp
        else -> 26.dp
    }
    val drift = LocalPlayerDesign.current.driftArtwork && state.isPlaying && !reduceMotion && LocalPlayerTransitions.current
    val zoom = if (drift) {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "artwork-drift")
        transition.animateFloat(1f, 1.075f, androidx.compose.animation.core.infiniteRepeatable(
            tween(animationDuration(9000)), androidx.compose.animation.core.RepeatMode.Reverse), label = "artwork-zoom")
    } else null
    val corner = radius * LocalArtworkCornerScale.current * LocalCornerRadiusScale.current
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().offset(y = artworkOffset).graphicsLayer {
            alpha = if (reduceMotion) 1f else 1f - (abs(verticalDrag) / 850f).coerceIn(0f, 0.16f)
            scaleX = if (reduceMotion) 1f else 1f - (abs(verticalDrag) / 6000f).coerceIn(0f, 0.035f)
            scaleY = scaleX
        }.then(gesture),
        contentAlignment = Alignment.Center,
    ) {
        val wanted = maxWidth * (artworkPercent / 110f).coerceIn(0.63f, 1f)
        val side = if (maxHeight.value.isFinite() && maxHeight > 0.dp) minOf(wanted, maxHeight - 12.dp).coerceAtLeast(96.dp) else wanted
        PlayerCrossfade(state.coverUrl,
            transition(Modifier.size(side)).then(doubleTap),
        ) { url -> Box(Modifier.fillMaxSize().graphicsLayer {
            scaleX = artworkScale; scaleY = artworkScale
            shadowElevation = 18.dp.toPx()
            shape = RoundedCornerShape(corner)
            clip = true
        }) {
            if (customArtwork != null) {
                customArtwork(url, Modifier.fillMaxSize())
            } else {
                artwork(url, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom?.value ?: 1f
                    scaleY = scaleX
                })
            }
            video(url)
        } }
        if (heart.value in 0.001f..0.999f) {
            val k = heart.value
            androidx.compose.foundation.Canvas(Modifier.size(176.dp)) {
                repeat(10) { i ->
                    val angle = i * kotlin.math.PI / 5
                    val distance = size.minDimension * (0.23f + 0.25f * k)
                    drawCircle(Color.White.copy(alpha = 1f - k), (2f + i % 3).dp.toPx() * (1f - k),
                        center + androidx.compose.ui.geometry.Offset(kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat()) * distance)
                }
            }
            Icon(
                Icons.Rounded.Favorite,
                null,
                tint = Color.White.copy(alpha = (1f - k) * 0.95f),
                modifier = Modifier.size(110.dp).graphicsLayer {
                    val sc = 0.6f + 0.6f * kotlin.math.sin(k * kotlin.math.PI.toFloat() * 0.6f)
                    scaleX = sc
                    scaleY = sc
                },
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = state.isBuffering,
            enter = androidx.compose.animation.fadeIn(tween(playerTransitionDuration(180))),
            exit = androidx.compose.animation.fadeOut(tween(playerTransitionDuration(180))),
        ) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)), contentAlignment = Alignment.Center) {
                loading(Modifier.size(40.dp))
            }
        }
    }
}
