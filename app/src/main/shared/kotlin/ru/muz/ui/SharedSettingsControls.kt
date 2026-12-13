package ru.muz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import ru.muz.settings.AppStyle

@Composable
internal fun SettingsCard(
    title: String? = null,
    footer: String? = null,
    introducedIn: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalAppStyle.current == AppStyle.GLASS
    val minimal = LocalAppStyle.current == AppStyle.MINIMAL
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape((if (minimal) 10.dp else 22.dp) * LocalCornerRadiusScale.current.coerceIn(0.2f, 1.4f))
    Column(Modifier.fillMaxWidth().padding(top = if (title != null) 18.dp else 10.dp)) {
        if (title != null) {
            Row(
                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    title, color = SoftText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (introducedIn != null) NewFeatureBadge(introducedIn)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .clip(shape)
                .background(
                    when {
                        glass -> scheme.surface.copy(alpha = 0.46f)
                        minimal -> scheme.surfaceContainerLow
                        else -> scheme.surfaceContainer
                    },
                )
                .then(if (glass) Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), shape) else Modifier)
                .padding(vertical = 6.dp),
            content = content,
        )
        if (footer != null) {
            Text(
                footer,
                color = SoftText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceRow(
    title: String?,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        if (title != null) Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = if (option == selected) {
                        { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                    } else null,
                )
            }
        }
    }
}

@Composable
internal fun SettingsHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Назад") }
        androidx.compose.animation.Crossfade(title, Modifier.weight(1f), androidx.compose.animation.core.tween(animationDuration(200)), label = "settings-title") { value ->
            FitText(value, fontSize = 22.sp, minFontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, end = 12.dp))
        }
    }
}

@Composable
internal fun NavRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = SoftText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = SoftText, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    enabled: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> SoftText
        destructive -> MaterialTheme.colorScheme.error
        else -> Accent
    }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                color = if (destructive && enabled) MaterialTheme.colorScheme.error else if (enabled) MaterialTheme.colorScheme.onSurface else SoftText,
            )
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = SoftText, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
internal fun SettingSwitch(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = SoftText, fontSize = 12.sp, lineHeight = 16.sp)
        }
        AriaSwitch(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
internal fun SettingSlider(
    title: String,
    value: Int,
    range: IntRange,
    step: Int,
    label: (Int) -> String,
    onChange: (Int) -> Unit,
) {
    fun snap(raw: Float): Int =
        (range.first + ((raw - range.first) / step).roundToInt() * step).coerceIn(range.first, range.last)
    val stops = ((range.last - range.first) / step - 1).coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
            Text(label(value), color = SoftText, fontSize = 13.sp, maxLines = 1)
        }
        StyledSlider(
            value = value.toFloat(),
            onValueChange = { raw -> snap(raw).let { if (it != value) onChange(it) } },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = stops,
        )
    }
}
