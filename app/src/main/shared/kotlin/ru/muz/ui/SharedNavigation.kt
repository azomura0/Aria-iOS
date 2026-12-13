package ru.muz.ui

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
import kotlin.math.abs
import ru.muz.settings.AppStyle
import androidx.compose.ui.graphics.vector.ImageVector

internal const val TAB_HOLD_MS = 420L

@Composable
internal fun <T> SharedAriaTabBar(
    tabs: List<T>,
    selected: T,
    onTab: (T) -> Unit,
    showLabels: Boolean,
    haptics: Boolean,
    insets: Boolean = true,
    onHold: ((T) -> Unit)? = null,
    style: AppStyle = AppStyle.CLASSIC,
    reduce: Boolean = false,
    title: (T) -> String,
    tabIcon: @Composable (T, Boolean) -> ImageVector,
    glassEffect: @Composable (Modifier, Shape, Float) -> Modifier = { modifier, shape, _ -> modifier.clip(shape) },
    animationDuration: (Int) -> Int = { it },
) {
    if (tabs.isEmpty()) return
    val glass = style == AppStyle.GLASS
    val index = tabs.indexOf(selected).coerceAtLeast(0)
    var holding by remember { mutableStateOf<Int?>(null) }
    val hold by androidx.compose.runtime.rememberUpdatedState(onHold)
    val lead = remember { Animatable(index.toFloat()) }
    val trail = remember { Animatable(index.toFloat()) }
    var drag by remember { mutableStateOf<Float?>(null) }
    val press by animateFloatAsState(if (drag != null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "tab-press")
    LaunchedEffect(index, drag) {
        val target = drag ?: index.toFloat()
        if (drag != null || reduce) {
            lead.snapTo(target)
            trail.snapTo(target)
            return@LaunchedEffect
        }
        val forward = target >= lead.value
        val front = if (forward) lead else trail
        val back = if (forward) trail else lead
        launch { front.animateTo(target, spring(dampingRatio = 0.82f, stiffness = 520f)) }
        launch { back.animateTo(target, spring(dampingRatio = 0.86f, stiffness = 170f)) }
    }
    val haptic = LocalHapticFeedback.current
    val currentSelected by androidx.compose.runtime.rememberUpdatedState(selected)
    val select by androidx.compose.runtime.rememberUpdatedState(onTab)
    val scheme = MaterialTheme.colorScheme
    val barHeight = if (glass) 64.dp else if (showLabels) 72.dp else 60.dp
    val glassShape = RoundedCornerShape(50)
    val outer = if (glass) {
        Modifier.then(if (insets) Modifier.navigationBarsPadding() else Modifier)
            .padding(start = 14.dp, end = 14.dp, bottom = 8.dp, top = 2.dp)
            .fillMaxWidth().height(barHeight)
            .graphicsLayer {
                val k = 1f + 0.025f * press
                scaleX = k
                scaleY = k
            }
            .let { glassEffect(it, glassShape, press) }
    } else {
        Modifier.fillMaxWidth()
            .background(if (style == AppStyle.MINIMAL) scheme.background else scheme.surfaceContainer)
            .then(
                if (style == AppStyle.MINIMAL) Modifier.drawWithContent {
                    drawContent()
                    drawLine(scheme.onSurface.copy(alpha = 0.12f), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                } else Modifier,
            )
            .then(if (insets) Modifier.navigationBarsPadding() else Modifier)
            .height(barHeight)
    }
    BoxWithConstraints(outer) {
        val count = tabs.size.coerceAtLeast(1)
        val tabWidth = maxWidth / count
        val density = androidx.compose.ui.platform.LocalDensity.current
        val tabPx = with(density) { tabWidth.toPx() }
        val from = minOf(lead.value, trail.value)
        val to = maxOf(lead.value, trail.value)
        val indicatorColor = when (style) {
            AppStyle.GLASS -> scheme.onSurface.copy(alpha = 0.09f + 0.05f * press)
            AppStyle.MINIMAL -> scheme.onSurface.copy(alpha = 0.08f)
            AppStyle.MATERIAL_YOU -> scheme.primaryContainer
            AppStyle.CLASSIC -> scheme.secondaryContainer
        }
        if (glass) {
            val inset = 5.dp
            Box(
                Modifier
                    .offset(x = tabWidth * from + inset)
                    .padding(vertical = inset)
                    .width(tabWidth * (to - from + 1f) - inset * 2)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val k = 1f + 0.08f * press
                        scaleX = k
                        scaleY = k
                    }
                    .clip(RoundedCornerShape(50))
                    .background(indicatorColor)
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f + 0.25f * press), Color.White.copy(alpha = 0.05f))),
                        RoundedCornerShape(50),
                    ),
            )
        } else {
            val pillWidth = if (style == AppStyle.MATERIAL_YOU) 64.dp else 56.dp
            val pillHeight = 32.dp
            Box(
                Modifier
                    .offset(x = tabWidth * from + (tabWidth - pillWidth) / 2, y = if (showLabels) 10.dp else (barHeight - pillHeight) / 2)
                    .size(tabWidth * (to - from) + pillWidth, pillHeight)
                    .clip(if (style == AppStyle.MINIMAL) RoundedCornerShape(8.dp) else RoundedCornerShape(50))
                    .background(indicatorColor),
            )
        }
        Row(
            Modifier.fillMaxSize().pointerInput(tabs, tabPx) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val startX = down.position.x
                    var moved = false
                    var last = startX
                    val pressed = (startX / tabPx).toInt().coerceIn(0, count - 1)
                    val holdAction = hold
                    if (holdAction != null) {
                        holding = pressed
                        var released = false
                        val waited = withTimeoutOrNull(TAB_HOLD_MS) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    released = true
                                    break
                                }
                                last = change.position.x
                                if (abs(last - startX) > viewConfiguration.touchSlop) break
                            }
                        }
                        holding = null
                        if (waited == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            holdAction(tabs[pressed])
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                            }
                            return@awaitEachGesture
                        }
                        if (released) {
                            val tab = tabs[pressed]
                            if (tab != currentSelected && haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            select(tab)
                            return@awaitEachGesture
                        }
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        last = change.position.x
                        if (!moved && abs(last - startX) > viewConfiguration.touchSlop) moved = true
                        if (moved) {
                            val position = (last / tabPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                            val before = drag?.let { kotlin.math.round(it).toInt() }
                            drag = position
                            val now = kotlin.math.round(position).toInt()
                            if (haptics && before != null && before != now) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            change.consume()
                        }
                    }
                    val target = (last / tabPx).toInt().coerceIn(0, count - 1)
                    drag = null
                    val tab = tabs[target]
                    if (tab != currentSelected && haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    select(tab)
                }
            },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, item ->
                val focus = drag?.let { (1f - abs(it - i)).coerceIn(0f, 1f) }
                val active = if (focus != null) focus > 0.5f else item == selected
                val chosen = item == selected
                TabItem(title(item), tabIcon(item, active), active, showLabels, glass, holding == i, style, reduce, animationDuration, Modifier.weight(1f).fillMaxHeight().semantics {
                    role = Role.Tab
                    this.selected = chosen
                    contentDescription = title(item)
                    onClick(label = title(item)) { onTab(item); true }
                    if (onHold != null) onLongClick(label = "Быстрые действия") { onHold(item); true }
                })
            }
        }
    }
}

@Composable
private fun TabItem(
    title: String, icon: ImageVector, active: Boolean, label: Boolean, glass: Boolean, holding: Boolean,
    style: AppStyle, reduce: Boolean, animationDuration: (Int) -> Int, modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val squeeze by animateFloatAsState(
        if (holding && !reduce) 0.82f else 1f,
        if (holding) tween(TAB_HOLD_MS.toInt(), easing = androidx.compose.animation.core.LinearOutSlowInEasing) else spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "tab-hold",
    )
    val pop = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active && !reduce) {
            pop.snapTo(0.96f)
            pop.animateTo(1f, tween(160))
        }
    }
    val tint by animateColorAsState(
        when {
            active && glass -> Accent
            active && style == AppStyle.MATERIAL_YOU -> scheme.onPrimaryContainer
            active && style == AppStyle.CLASSIC -> scheme.onSecondaryContainer
            active -> scheme.onSurface
            else -> scheme.onSurface.copy(alpha = if (glass) 0.91f else 0.62f)
        },
        tween(animationDuration(200)),
        label = "tab-tint",
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(
            icon,
            null,
            tint = tint,
            modifier = Modifier.size(24.dp).graphicsLayer {
                scaleX = pop.value * squeeze
                scaleY = pop.value * squeeze
            },
        )
        if (label) {
            SharedFitText(
                title,
                fontSize = if (glass) 11.sp else 12.sp,
                minFontSize = 9.sp,
                color = tint,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.padding(top = if (glass) 2.dp else 6.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}
