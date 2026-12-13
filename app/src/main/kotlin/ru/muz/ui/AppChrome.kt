package ru.muz.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import kotlin.math.abs
import ru.muz.settings.AppStyle

val LocalAppStyle = staticCompositionLocalOf { AppStyle.CLASSIC }
val LocalGlassStrength = staticCompositionLocalOf { 0.6f }

internal object CookieShape : Shape {
    private val polygon = RoundedPolygon.star(
        numVerticesPerRadius = 9,
        innerRadius = 0.82f,
        rounding = CornerRounding(0.32f),
        innerRounding = CornerRounding(0.32f),
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = polygon.toPath().asComposePath()
        val matrix = Matrix()
        matrix.translate(size.width / 2f, size.height / 2f)
        matrix.scale(size.width / 2f, size.height / 2f)
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

@Composable
internal fun AriaTabBar(
    tabs: List<MainTab>,
    selected: MainTab,
    onTab: (MainTab) -> Unit,
    showLabels: Boolean,
    backdrop: GlassBackdrop?,
    haptics: Boolean,
    insets: Boolean = true,
    onHold: ((MainTab) -> Unit)? = null,
) {
    val pack = LocalIconPack.current
    val speed = LocalAnimationSpeed.current
    val reduceMotion = LocalReduceMotion.current
    SharedAriaTabBar(
        tabs, selected, onTab, showLabels, haptics = haptics, insets = insets, onHold = onHold,
        style = LocalAppStyle.current, reduce = reduceMotion,
        title = { tr(it.title) },
        tabIcon = { item, active ->
            (if (pack.solar) SolarIcons.forTab(item, active, pack) else null) ?: AriaIcons.forTab(item, active)
        },
        glassEffect = { modifier, shape, press -> modifier.glass(backdrop, shape, pressed = press) },
        animationDuration = { if (reduceMotion) 1 else (it / speed).toInt().coerceIn(1, 10_000) },
    )
}

internal fun stylePreset(settings: ru.muz.settings.AppSettings, style: AppStyle): ru.muz.settings.AppSettings = when (style) {
    AppStyle.CLASSIC -> settings.copy(appStyle = style)
    AppStyle.MATERIAL_YOU -> settings.copy(
        appStyle = style,
        useDynamicColors = true,
        playShape = ru.muz.settings.PlayShape.COOKIE,
        seekStyle = ru.muz.settings.SeekStyle.WAVY,
        accentControls = true,
    )
    AppStyle.GLASS -> settings.copy(
        appStyle = style,
        useDynamicColors = false,
        accentStyle = ru.muz.settings.AccentStyle.BLUE,
        playShape = ru.muz.settings.PlayShape.CIRCLE,
        seekStyle = ru.muz.settings.SeekStyle.CAPSULE,
        coverAccent = true,
        pulseBackground = true,
    )
    AppStyle.MINIMAL -> settings.copy(
        appStyle = style,
        useDynamicColors = false,
        coverAccent = false,
        accentControls = false,
        playShape = ru.muz.settings.PlayShape.SQUARE,
        seekStyle = ru.muz.settings.SeekStyle.HAIRLINE,
    )
}

internal fun styleName(style: AppStyle): String = when (style) {
    AppStyle.CLASSIC -> "Классика"
    AppStyle.MATERIAL_YOU -> "Material You"
    AppStyle.GLASS -> "Стекло"
    AppStyle.MINIMAL -> "Минимал"
}

internal fun styleHint(style: AppStyle): String = when (style) {
    AppStyle.CLASSIC -> "Привычный вид Aria"
    AppStyle.MATERIAL_YOU -> "Цвета от обоев, мягкие формы"
    AppStyle.GLASS -> "Размытые панели поверх контента"
    AppStyle.MINIMAL -> "Чёрно-белый, без лишнего"
}

@Composable
internal fun Modifier.pressScale(amount: Float = 0.96f): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed && !LocalReduceMotion.current) amount else 1f,
        PressSpring,
        label = "press-scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                waitForUpOrCancellation()
                pressed = false
            }
        }
}

