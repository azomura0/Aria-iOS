package ru.muz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

internal data class NowPlaying(val mediaId: String = "", val isPlaying: Boolean = false) {
    fun matches(trackId: String): Boolean =
        mediaId.isNotBlank() && trackId.isNotBlank() &&
            (mediaId == trackId || mediaId.substringBefore(':') == trackId.substringBefore(':'))
}

internal val LocalNowPlaying = compositionLocalOf { NowPlaying() }

@Composable
internal fun ThinSeekBar(
    progress: Float,
    onProgress: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Accent,
    mediaId: String = "",
    enabled: Boolean = true,
    bufferedProgress: Float = 0f,
    onPreview: (Float?) -> Unit = {},
    animated: Boolean = false,
) {
    val style = LocalSeekStyle.current
    val reduce = LocalReduceMotion.current
    val phase = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(style, animated, reduce) {
        if (style == ru.muz.settings.SeekStyle.WAVY && animated && !reduce) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    if (last != 0L) phase.floatValue = (phase.floatValue + (now - last) / 1_000_000_000f * 5f) % (2f * kotlin.math.PI.toFloat())
                    last = now
                }
            }
        }
    }
    val target = progress.coerceIn(0f, 1f)
    var draft by remember(mediaId) { mutableStateOf<Float?>(null) }
    var pending by remember(mediaId) { mutableStateOf<Float?>(null) }
    val previewCallback by rememberUpdatedState(onPreview)
    val progressCallback by rememberUpdatedState(onProgress)
    LaunchedEffect(draft, pending) { previewCallback(draft ?: pending) }
    LaunchedEffect(target, pending) {
        if (pending != null && kotlin.math.abs(target - pending!!) < 0.008f) pending = null
    }
    LaunchedEffect(pending) {
        if (pending != null) {
            kotlinx.coroutines.delay(1_500)
            pending = null
        }
    }
    val active = draft != null
    val grow by androidx.compose.animation.core.animateFloatAsState(
        if (active) 1f else 0f, tween(animationDuration(160)), label = "seek-grow",
    )
    val wave by androidx.compose.animation.core.animateFloatAsState(
        if (style == ru.muz.settings.SeekStyle.WAVY && animated && !active && !reduce) 1f else 0f,
        tween(animationDuration(420)), label = "seek-wave",
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    val fill = when {
        !enabled -> trackColor
        style == ru.muz.settings.SeekStyle.CAPSULE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
        else -> accent
    }
    val shown = draft ?: pending ?: target
    val density = androidx.compose.ui.platform.LocalDensity.current
    val inset = with(density) { (if (style == ru.muz.settings.SeekStyle.CAPSULE) 6.dp else 10.dp).toPx() }
    Box(
        modifier.fillMaxWidth().height(48.dp)
            .semantics {
                contentDescription = tr("Позиция воспроизведения")
                progressBarRangeInfo = ProgressBarRangeInfo(shown.coerceIn(0f, 1f), 0f..1f)
                if (enabled) setProgress { value -> progressCallback(value.coerceIn(0f, 1f)); true } else disabled()
            }
            .pointerInput(enabled, mediaId) {
                if (!enabled) return@pointerInput
                fun at(x: Float) = ((x - inset) / (size.width - inset * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    draft = at(down.position.x)
                    down.consume()
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (change.isConsumed && change.positionChange() == androidx.compose.ui.geometry.Offset.Zero) continue
                        draft = at(change.position.x)
                        change.consume()
                    }
                    val value = draft
                    draft = null
                    if (!cancelled && value != null) {
                        pending = value
                        progressCallback(value)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2
            val start = inset
            val end = size.width - inset
            val x = start + (end - start) * shown.coerceIn(0f, 1f)
            val buffered = start + (end - start) * bufferedProgress.coerceIn(0f, 1f)
            val round = StrokeCap.Round
            when (style) {
                ru.muz.settings.SeekStyle.CAPSULE -> {
                    val h = (6.dp + 6.dp * grow).toPx()
                    val corner = androidx.compose.ui.geometry.CornerRadius(h / 2f)
                    drawRoundRect(trackColor, androidx.compose.ui.geometry.Offset(start - h / 2f, y - h / 2f), androidx.compose.ui.geometry.Size(end - start + h, h), corner)
                    drawRoundRect(fill.copy(alpha = fill.alpha * 0.25f), androidx.compose.ui.geometry.Offset(start - h / 2f, y - h / 2f), androidx.compose.ui.geometry.Size(buffered - start + h, h), corner)
                    drawRoundRect(fill, androidx.compose.ui.geometry.Offset(start - h / 2f, y - h / 2f), androidx.compose.ui.geometry.Size(x - start + h, h), corner)
                }
                ru.muz.settings.SeekStyle.HAIRLINE -> {
                    val stroke = 2.dp.toPx()
                    drawLine(trackColor, androidx.compose.ui.geometry.Offset(start, y), androidx.compose.ui.geometry.Offset(end, y), stroke, round)
                    drawLine(fill, androidx.compose.ui.geometry.Offset(start, y), androidx.compose.ui.geometry.Offset(x, y), stroke, round)
                    drawCircle(fill, (4.dp + 3.dp * grow).toPx(), androidx.compose.ui.geometry.Offset(x, y))
                }
                else -> {
                    val stroke = 4.dp.toPx()
                    val gap = 5.dp.toPx()
                    drawLine(trackColor, androidx.compose.ui.geometry.Offset((x + gap).coerceAtMost(end), y), androidx.compose.ui.geometry.Offset(end, y), stroke, round)
                    drawLine(fill.copy(alpha = fill.alpha * 0.25f), androidx.compose.ui.geometry.Offset((x + gap).coerceAtMost(end), y), androidx.compose.ui.geometry.Offset(buffered.coerceAtLeast(x + gap).coerceAtMost(end), y), stroke, round)
                    val playedEnd = (x - gap).coerceAtLeast(start)
                    if (playedEnd > start) {
                        if (wave > 0.01f) {
                            val amplitude = 3.dp.toPx() * wave
                            val length = 22.dp.toPx()
                            val path = androidx.compose.ui.graphics.Path()
                            var px = start
                            while (true) {
                                val ramp = ((px - start) / (length * 0.5f)).coerceAtMost(1f) * ((playedEnd - px) / (length * 0.5f)).coerceIn(0f, 1f)
                                val py = y + amplitude * ramp * kotlin.math.sin((px - start) / length * 2f * kotlin.math.PI.toFloat() - phase.floatValue)
                                if (px == start) path.moveTo(px, py) else path.lineTo(px, py)
                                if (px >= playedEnd) break
                                px = (px + 2f).coerceAtMost(playedEnd)
                            }
                            drawPath(path, fill, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                        } else {
                            drawLine(fill, androidx.compose.ui.geometry.Offset(start, y), androidx.compose.ui.geometry.Offset(playedEnd, y), stroke, round)
                        }
                    }
                    val thumbW = 6.dp.toPx()
                    val thumbH = (20.dp + 8.dp * grow).toPx()
                    drawRoundRect(
                        fill,
                        androidx.compose.ui.geometry.Offset(x - thumbW / 2f, y - thumbH / 2f),
                        androidx.compose.ui.geometry.Size(thumbW, thumbH),
                        androidx.compose.ui.geometry.CornerRadius(thumbW / 2f),
                    )
                }
            }
        }
    }
}
