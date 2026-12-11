package com.shishirip.blespam.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shishirip.blespam.ble.Catalog
import com.shishirip.blespam.ble.ModeGroup
import com.shishirip.blespam.ble.Platform
import com.shishirip.blespam.ble.SpamEngine
import com.shishirip.blespam.ble.SpamMode
import kotlin.math.roundToInt

@Composable
fun SpamScreen(
    activeIds: Set<String>,
    intervalMs: Int,
    packets: Long,
    haptics: Haptics,
    onIntervalChange: (Int) -> Unit,
    onToggleMode: (SpamMode) -> Unit,
    onToggleGroup: (List<SpamMode>) -> Unit,
    onStopAll: () -> Unit,
    onOpenDevices: (Platform) -> Unit,
    modifier: Modifier = Modifier
) {
    val expanded = remember { mutableStateMapOf<Platform, Boolean>() }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                activeCount = activeIds.size,
                intervalMs = intervalMs,
                packets = packets,
                haptics = haptics,
                onIntervalChange = onIntervalChange,
                onStopAll = onStopAll
            )
        }

        items(Catalog.groups.size) { index ->
            val group = Catalog.groups[index]
            PlatformCard(
                group = group,
                activeIds = activeIds,
                expanded = expanded[group.platform] ?: true,
                onExpand = {
                    haptics.tick()
                    expanded[group.platform] = !(expanded[group.platform] ?: true)
                },
                onToggleMode = onToggleMode,
                onToggleGroup = { onToggleGroup(group.modes) },
                onOpenDevices = { onOpenDevices(group.platform) }
            )
        }

        item {
            EverythingCard(
                active = Catalog.everything.id in activeIds,
                onToggle = { onToggleMode(Catalog.everything) }
            )
        }
    }
}

@Composable
private fun HeroCard(
    activeCount: Int,
    intervalMs: Int,
    packets: Long,
    haptics: Haptics,
    onIntervalChange: (Int) -> Unit,
    onStopAll: () -> Unit
) {
    val live = activeCount > 0
    OutlinedBlock(modifier = Modifier.fillMaxWidth(), highlighted = live) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Broadcast", modifier = Modifier.weight(1f))
                StatusPill(live = live, count = activeCount)
            }

            Spacer(Modifier.height(18.dp))
            SignalWave(
                active = live,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            )
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Interval",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.weight(1f))
                StepperButton(
                    icon = Icons.Default.Remove,
                    description = "Decrease interval",
                    onClick = {
                        haptics.tick()
                        onIntervalChange(intervalMs - 5)
                    }
                )
                Text(
                    text = "$intervalMs ms",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                StepperButton(
                    icon = Icons.Default.Add,
                    description = "Increase interval",
                    onClick = {
                        haptics.tick()
                        onIntervalChange(intervalMs + 5)
                    }
                )
            }

            Slider(
                value = intervalMs.toFloat(),
                onValueChange = { onIntervalChange(it.roundToInt()) },
                valueRange = SpamEngine.MIN_INTERVAL_MS.toFloat()..SpamEngine.MAX_INTERVAL_MS.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.onBackground,
                    activeTrackColor = MaterialTheme.colorScheme.onBackground,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Stat(label = "Packets", value = formatCount(packets), modifier = Modifier.weight(1f))
                Stat(label = "Active", value = activeCount.toString(), modifier = Modifier.weight(1f))
            }

            AnimatedVisibility(
                visible = live,
                enter = fadeIn(tween(220)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(220, easing = FastOutSlowInEasing))
            ) {
                Column {
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onBackground)
                            .clickable {
                                haptics.tap()
                                onStopAll()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Stop everything",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.background
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(live: Boolean, count: Int) {
    val container = if (live) {
        MaterialTheme.colorScheme.onBackground
    } else {
        Color.Transparent
    }
    val content = if (live) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (live) {
            LiveDot(color = content, size = 7.dp)
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = if (live) "Live · $count" else "Idle",
            style = MaterialTheme.typography.labelSmall,
            color = content
        )
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PlatformCard(
    group: ModeGroup,
    activeIds: Set<String>,
    expanded: Boolean,
    onExpand: () -> Unit,
    onToggleMode: (SpamMode) -> Unit,
    onToggleGroup: () -> Unit,
    onOpenDevices: () -> Unit
) {
    val activeInCard = group.modes.count { it.id in activeIds }
    val anyActive = activeInCard > 0
    // The "All" row is only lit once every mode in the card is running, so
    // switching a single mode on never makes it look like the whole group is on.
    val allActive = activeInCard == group.modes.size
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "chevron"
    )

    OutlinedBlock(modifier = Modifier.fillMaxWidth(), highlighted = anyActive) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpand() }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.platform.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = group.platform.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (anyActive) {
                    Text(
                        text = "$activeInCard/${group.modes.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(200)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeRow(
                        title = "All ${group.platform.title}",
                        detail = if (allActive) "Stop every mode" else "Start every mode",
                        active = allActive,
                        onToggle = onToggleGroup
                    )
                    group.modes.forEach { mode ->
                        ModeRow(
                            title = mode.title,
                            detail = mode.detail,
                            active = mode.id in activeIds,
                            onToggle = { onToggleMode(mode) }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenDevices() }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Choose a specific device",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EverythingCard(active: Boolean, onToggle: () -> Unit) {
    OutlinedBlock(modifier = Modifier.fillMaxWidth(), highlighted = active) {
        Column(modifier = Modifier.padding(8.dp)) {
            ModeRow(
                title = "Everything",
                detail = "Cycles through every payload the app knows",
                active = active,
                onToggle = onToggle
            )
        }
    }
}

private fun formatCount(value: Long): String = String.format("%,d", value)
