package com.shishirip.blespam.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Small uppercase caption used to separate blocks of content. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** A dot that breathes while a mode is transmitting. */
@Composable
fun LiveDot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live-dot")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live-dot-alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

/**
 * Travelling wave that visualises an active broadcast and settles into a flat
 * line as soon as everything is switched off.
 */
@Composable
fun SignalWave(active: Boolean, modifier: Modifier = Modifier, bars: Int = 28) {
    val transition = rememberInfiniteTransition(label = "signal")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing)
        ),
        label = "signal-phase"
    )
    val level by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "signal-level"
    )
    val on = MaterialTheme.colorScheme.onBackground

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(bars) { index ->
            val wave = abs(sin((phase * 2f * PI.toFloat() * 2f) + index * 0.42f))
            val height = 0.12f + level * (0.18f + 0.7f * wave)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(height.coerceIn(0.08f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(on.copy(alpha = 0.18f + 0.82f * level))
            )
        }
    }
}

/** Display only switch; the surrounding row owns the click. */
@Composable
fun MonoSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    activeTrackColor: Color = MaterialTheme.colorScheme.onBackground,
    activeThumbColor: Color = MaterialTheme.colorScheme.background,
    inactiveThumbColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.onBackground
) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "switch-progress"
    )
    val track = lerp(Color.Transparent, activeTrackColor, progress)
    val thumb = lerp(inactiveThumbColor, activeThumbColor, progress)

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(track)
            .border(1.dp, borderColor, CircleShape)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (20 * progress).dp)
                .padding(3.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(thumb)
        )
    }
}

/** One toggleable mode inside a platform card. */
@Composable
fun ModeRow(
    title: String,
    detail: String,
    active: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "row-container"
    )
    val content by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "row-content"
    )
    val press by animateFloatAsState(
        targetValue = if (active) 1f else 0.985f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "row-scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(press)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .clickable { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = content.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (active) {
            LiveDot(color = content, modifier = Modifier.padding(end = 10.dp))
        }
        MonoSwitch(
            checked = active,
            activeTrackColor = content,
            activeThumbColor = MaterialTheme.colorScheme.onBackground,
            inactiveThumbColor = content.copy(alpha = 0.45f),
            borderColor = content
        )
    }
}

/** Plain bordered container used for every card in the app. */
@Composable
fun OutlinedBlock(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val border by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onBackground
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "block-border"
    )
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, border, MaterialTheme.shapes.medium)
    ) {
        content()
    }
}

/** Compact stat used inside the hero card. */
@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
