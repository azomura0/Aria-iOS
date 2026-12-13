package ru.muz.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.*
import platform.Foundation.*
import ru.muz.settings.*
import kotlin.math.roundToInt
import kotlin.time.TimeSource

internal val LocalPlayerDesign = staticCompositionLocalOf { AppSettings() }
internal val LocalArtworkCornerScale = compositionLocalOf { 1f }
internal val LocalCornerRadiusScale = compositionLocalOf { 1f }
internal val LocalAppStyle = compositionLocalOf { AppStyle.CLASSIC }
internal val LocalPlayShape = compositionLocalOf { PlayShape.CIRCLE }
internal val LocalSeekStyle = compositionLocalOf { SeekStyle.WAVY }
internal val LocalHighContrast = compositionLocalOf { false }
internal val LocalReduceMotion = compositionLocalOf { false }
internal val LocalPlayerTransitions = compositionLocalOf { true }
internal val LocalAnimateLoading = compositionLocalOf { true }
internal val LocalAriaLanguage = compositionLocalOf { "ru" }

internal val Accent @Composable get() = MaterialTheme.colorScheme.primary
internal val PlayerAccent @Composable get() = Accent
internal val OnPlayerAccent @Composable get() = MaterialTheme.colorScheme.onPrimary
internal val AppBackground @Composable get() = MaterialTheme.colorScheme.background
internal val SoftText @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val HyphenatedText @Composable get() = androidx.compose.material3.LocalTextStyle.current.copy(
    hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph,
)

internal fun <T> followFinger(dragging: Boolean): androidx.compose.animation.core.AnimationSpec<T> =
    if (dragging) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.72f, stiffness = 420f)

internal val PressSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 700f)
internal val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val clockOrigin = TimeSource.Monotonic.markNow()
internal fun playbackClockMs() = clockOrigin.elapsedNow().inWholeMilliseconds

@Composable
internal fun animationDuration(baseMs: Int): Int =
    if (LocalReduceMotion.current) 1 else (baseMs * 100f / LocalPlayerDesign.current.animationSpeedPercent).roundToInt().coerceIn(1, 10_000)

internal fun playShape(shape: PlayShape): Shape = when (shape) {
    PlayShape.CIRCLE -> CircleShape
    PlayShape.SQUIRCLE -> RoundedCornerShape(30)
    PlayShape.SQUARE -> RoundedCornerShape(14.dp)
    PlayShape.COOKIE -> CircleShape
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
private val english: JsonObject by lazy {
    runCatching {
        val path = NSBundle.mainBundle.pathForResource("en", ofType = "json") ?: return@runCatching null
        val content = NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) ?: return@runCatching null
        Json.parseToJsonElement(content.toString()).jsonObject
    }.getOrNull() ?: JsonObject(emptyMap())
}

internal fun tr(text: String): String = text

@Composable
internal fun translated(text: String): String =
    if (LocalAriaLanguage.current == "en") (english[text] as? JsonPrimitive)?.contentOrNull ?: text else text

@Composable
internal fun FitText(
    text: String, fontSize: androidx.compose.ui.unit.TextUnit, minFontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontWeight: androidx.compose.ui.text.font.FontWeight? = null,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) {
    SharedFitText(translated(text), fontSize, minFontSize, modifier, color, fontWeight, lineHeight, letterSpacing)
}

@Composable
internal fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    androidx.compose.material3.Icon(imageVector, contentDescription?.let { translated(it) }, modifier, tint)
}

@Composable
internal fun MuzLoadingIndicator(modifier: Modifier = Modifier, color: Color = Accent) {
    CircularProgressIndicator(modifier, color = color, strokeWidth = 2.dp)
}

@Composable
internal fun NewFeatureBadge(introducedIn: Int) = Unit

@Composable
internal fun rememberAudioEnergy(active: Boolean): State<Float> {
    val energy = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        energy.floatValue = 0f
        if (active) {
            var start = 0L
            while (true) withFrameNanos { time ->
                if (start == 0L) start = time
                val phase = (time - start) / 1_000_000_000.0 * 4
                energy.floatValue = (0.25 + 0.18 * kotlin.math.sin(phase)).toFloat()
            }
        }
    }
    return energy
}
