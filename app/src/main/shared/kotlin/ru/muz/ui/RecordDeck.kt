package ru.muz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import ru.muz.player.PlayerState
import ru.muz.settings.Deck

@Composable
internal fun RecordDeck(
    mode: Deck,
    state: PlayerState,
    url: String?,
    artwork: @Composable (String?, Modifier) -> Unit,
) {
    var angle by remember(state.mediaId) { mutableFloatStateOf(0f) }
    val motion = state.isPlaying && LocalPlayerTransitions.current && !LocalReduceMotion.current
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            angle = (angle + (now - last).coerceIn(0L, 50_000_000L) * 0.00000010f) % 360f
            last = now
        }
    }

    val ink = PlayerAccent
    val progress = state.progress.coerceIn(0f, 1f)
    val black = Color(0xff111115)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (mode == Deck.VINYL) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.49f
                drawCircle(Brush.sweepGradient(listOf(black, Color(0xff414147), black, black, Color(0xff36363b), black)), radius)
                repeat(54) { i ->
                    drawCircle(Color.White.copy(alpha = if (i % 7 == 0) 0.16f else 0.055f),
                        radius * (0.44f + i * 0.010f), style = Stroke(0.55.dp.toPx()))
                }
                rotate(angle) { drawCircle(ink, radius * 0.009f, center + Offset(radius * 0.95f, 0f)) }
            }
            artwork(url, Modifier.fillMaxSize(0.405f).clip(CircleShape))
            Canvas(Modifier.fillMaxSize()) {
                val dimension = size.minDimension
                drawCircle(black, dimension * 0.022f)
                val pivot = Offset(dimension * 0.88f, dimension * 0.12f)
                val tip = Offset(dimension * (if (state.playWhenReady || state.isPlaying) 0.91f - 0.2f * progress else 0.95f), dimension * 0.56f)
                drawLine(black, pivot, tip, dimension * 0.035f, StrokeCap.Round)
                drawLine(Color.LightGray, pivot, tip, dimension * 0.018f, StrokeCap.Round)
                drawCircle(black, dimension * 0.064f, pivot)
                drawCircle(Color.Gray, dimension * 0.037f, pivot)
                drawCircle(ink, dimension * 0.022f, tip)
            }
        } else {
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.68f).clip(RoundedCornerShape(18.dp)).background(black),
                contentAlignment = Alignment.Center) {
                artwork(url, Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    drawRect(Brush.verticalGradient(listOf(black.copy(alpha = 0.24f), black.copy(alpha = 0.92f))))
                    drawRoundRect(black, Offset(width * 0.13f, height * 0.34f), Size(width * 0.74f, height * 0.32f), CornerRadius(height * 0.16f))
                    repeat(2) { i ->
                        val center = Offset(width * (0.29f + 0.42f * i), height * 0.5f)
                        drawCircle(Color.DarkGray, height * (0.105f + 0.05f * if (i == 0) 1f - progress else progress), center)
                        drawCircle(Color.LightGray, height * 0.09f, center)
                        drawCircle(black, height * 0.063f, center)
                        repeat(6) { j -> rotate(angle + j * 60f, center) {
                            drawLine(Color.LightGray, center + Offset(height * 0.04f, 0f), center + Offset(height * 0.07f, 0f), height * 0.018f)
                        } }
                    }
                    repeat(3) { i -> drawRect(ink.copy(alpha = 1f - i * 0.25f), Offset(0f, height * (0.78f + i * 0.04f)), Size(width, height * 0.026f)) }
                    repeat(4) { i -> drawCircle(Color.Gray, height * 0.014f,
                        Offset(width * (if (i % 2 == 0) 0.05f else 0.95f), height * (if (i < 2) 0.07f else 0.93f))) }
                }
            }
        }
    }
}
