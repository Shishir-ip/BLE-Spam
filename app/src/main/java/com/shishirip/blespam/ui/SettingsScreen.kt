package com.shishirip.blespam.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shishirip.blespam.data.ThemeMode

@Composable
fun SettingsScreen(
    theme: ThemeMode,
    hapticsEnabled: Boolean,
    extendedAdvertising: Boolean,
    keepScreenOn: Boolean,
    haptics: Haptics,
    onThemeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onExtendedChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onResetPackets: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            )
        }

        item {
            SettingsBlock(title = "Appearance") {
                SegmentedSelector(
                    options = ThemeMode.entries,
                    selected = theme,
                    onSelect = { mode ->
                        haptics.tap()
                        onThemeChange(mode)
                    }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (theme) {
                        ThemeMode.LIGHT -> "Always use the light palette."
                        ThemeMode.DARK -> "Always use the dark palette."
                        ThemeMode.AUTO -> "Follow the system setting."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        item {
            SettingsBlock(title = "Feedback") {
                SettingRow(
                    title = "Haptics",
                    detail = "Vibrate on presses and mode changes",
                    checked = hapticsEnabled,
                    onToggle = {
                        haptics.toggle(!hapticsEnabled)
                        onHapticsChange(!hapticsEnabled)
                    }
                )
            }
        }

        item {
            SettingsBlock(title = "Broadcast") {
                SettingRow(
                    title = "Extended advertising",
                    detail = "Use longer payloads when the radio allows it",
                    checked = extendedAdvertising,
                    onToggle = {
                        haptics.toggle(!extendedAdvertising)
                        onExtendedChange(!extendedAdvertising)
                    }
                )
                SettingRow(
                    title = "Keep screen on",
                    detail = "Stay awake while the app is open",
                    checked = keepScreenOn,
                    onToggle = {
                        haptics.toggle(!keepScreenOn)
                        onKeepScreenOnChange(!keepScreenOn)
                    }
                )
            }
        }

        item {
            SettingsBlock(title = "Maintenance") {
                ActionRow(
                    title = "Reset packet counter",
                    detail = "Set the transmitted packet total back to zero",
                    onClick = {
                        haptics.tap()
                        onResetPackets()
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsBlock(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = title, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        OutlinedBlock(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(8.dp)) { content() }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    detail: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        MonoSwitch(checked = checked)
    }
}

@Composable
private fun ActionRow(title: String, detail: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SegmentedSelector(
    options: List<ThemeMode>,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "segment-bg"
            )
            val foreground by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.background
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "segment-fg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(background)
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = foreground
                )
            }
        }
    }
}
