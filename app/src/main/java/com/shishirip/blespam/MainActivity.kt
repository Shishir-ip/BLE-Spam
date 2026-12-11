package com.shishirip.blespam

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.shishirip.blespam.ble.BleAdvertiser
import com.shishirip.blespam.ble.Catalog
import com.shishirip.blespam.ble.DeviceOption
import com.shishirip.blespam.ble.Platform
import com.shishirip.blespam.ble.SpamEngine
import com.shishirip.blespam.ble.SpamMode
import com.shishirip.blespam.ble.SpamNotification
import com.shishirip.blespam.data.Prefs
import com.shishirip.blespam.data.ThemeMode
import com.shishirip.blespam.ui.AboutScreen
import com.shishirip.blespam.ui.BleSpamTheme
import com.shishirip.blespam.ui.DevicePickerScreen
import com.shishirip.blespam.ui.Haptics
import com.shishirip.blespam.ui.SettingsScreen
import com.shishirip.blespam.ui.SpamScreen
import com.shishirip.blespam.update.UpdateManager
import com.shishirip.blespam.update.UpdateState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SpamEngine.init(this)
        setContent { AppRoot() }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    SPAM("Spam", Icons.Default.Bluetooth),
    SETTINGS("Settings", Icons.Default.Settings),
    ABOUT("About", Icons.Default.Info)
}

private sealed interface Route {
    data class Home(val tab: Tab) : Route
    data class Devices(val platform: Platform) : Route
}

private val Route.order: Int
    get() = when (this) {
        is Route.Home -> tab.ordinal
        is Route.Devices -> Tab.entries.size
    }

private fun requiredPermissions(): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_ADVERTISE)
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}

private fun bluetoothEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = manager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    return runCatching { adapter?.isEnabled == true }.getOrDefault(false)
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember { Prefs(context) }
    val haptics = remember { Haptics(context) }
    val scope = rememberCoroutineScope()
    val updateManager = remember { UpdateManager(context) }

    var theme by remember { mutableStateOf(prefs.theme) }
    var hapticsOn by remember { mutableStateOf(prefs.haptics) }
    var extended by remember { mutableStateOf(prefs.extendedAdvertising) }
    var keepAwake by remember { mutableStateOf(prefs.keepScreenOn) }
    var route by remember { mutableStateOf<Route>(Route.Home(Tab.SPAM)) }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }

    val activeIds by SpamEngine.active.collectAsState()
    val intervalMs by SpamEngine.interval.collectAsState()
    val packets by SpamEngine.packets.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val dark = when (theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> systemDark
    }

    LaunchedEffect(dark) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        window.setBackgroundDrawable(
            ColorDrawable(if (dark) Color.Black.toArgb() else Color.White.toArgb())
        )
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    LaunchedEffect(keepAwake) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        if (keepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        SpamEngine.setInterval(prefs.intervalMs)
        BleAdvertiser.extendedAdvertisingEnabled = prefs.extendedAdvertising
        haptics.enabled = prefs.haptics
    }

    LaunchedEffect(intervalMs) {
        delay(400)
        prefs.intervalMs = intervalMs
    }

    LaunchedEffect(activeIds.size) {
        SpamNotification.update(context, activeIds.size)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { !it }) haptics.blocked()
    }
    val bluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    LaunchedEffect(Unit) {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    val ensureReady: (() -> Unit) -> Unit = { action ->
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        when {
            missing.isNotEmpty() -> {
                haptics.blocked()
                permissionLauncher.launch(missing.toTypedArray())
            }

            !bluetoothEnabled(context) -> {
                haptics.blocked()
                bluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }

            else -> action()
        }
    }

    val onToggleMode: (SpamMode) -> Unit = { mode ->
        ensureReady {
            haptics.toggle(mode.id !in activeIds)
            SpamEngine.toggle(mode.id, mode.factory)
        }
    }

    val onToggleGroup: (List<SpamMode>) -> Unit = { modes ->
        ensureReady {
            // Only a fully running group counts as "on", so a partly running
            // group still starts the rest instead of switching everything off.
            val allActive = modes.all { it.id in activeIds }
            haptics.toggle(!allActive)
            if (allActive) {
                modes.forEach { SpamEngine.stop(it.id) }
            } else {
                modes.forEach { SpamEngine.start(it.id, it.factory) }
            }
        }
    }

    val onToggleDevice: (DeviceOption) -> Unit = { option ->
        ensureReady {
            haptics.toggle(option.id !in activeIds)
            SpamEngine.toggle(option.id, option.factory)
        }
    }

    var showExitPrompt by remember { mutableStateOf(false) }

    // Back walks one step towards the broadcast screen, and on the broadcast
    // screen it asks before the app closes.
    BackHandler {
        haptics.tap()
        val current = route
        when {
            current is Route.Devices -> route = Route.Home(Tab.SPAM)
            current is Route.Home && current.tab != Tab.SPAM -> route = Route.Home(Tab.SPAM)
            else -> showExitPrompt = true
        }
    }

    if (showExitPrompt) {
        ExitPrompt(
            broadcasting = activeIds.isNotEmpty(),
            onDismiss = { showExitPrompt = false },
            onConfirm = {
                showExitPrompt = false
                SpamEngine.stopAll()
                SpamNotification.cancel(context)
                (context as? Activity)?.finish()
            }
        )
    }

    BleSpamTheme(dark = dark) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            val forward = targetState.order >= initialState.order
                            val offset = if (forward) 1 else -1
                            (slideInHorizontally(
                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                            ) { width -> offset * width / 8 } + fadeIn(tween(220))) togetherWith
                                fadeOut(tween(150, easing = FastOutSlowInEasing))
                        },
                        label = "route"
                    ) { current ->
                        when (current) {
                            is Route.Devices -> DevicePickerScreen(
                                platform = current.platform,
                                activeIds = activeIds,
                                haptics = haptics,
                                onToggle = onToggleDevice,
                                onBack = { route = Route.Home(Tab.SPAM) }
                            )

                            is Route.Home -> when (current.tab) {
                                Tab.SPAM -> SpamScreen(
                                    activeIds = activeIds,
                                    intervalMs = intervalMs,
                                    packets = packets,
                                    haptics = haptics,
                                    onIntervalChange = { SpamEngine.setInterval(it) },
                                    onToggleMode = onToggleMode,
                                    onToggleGroup = onToggleGroup,
                                    onStopAll = {
                                        SpamEngine.stopAll()
                                        SpamNotification.cancel(context)
                                    },
                                    onOpenDevices = { platform ->
                                        haptics.tap()
                                        route = Route.Devices(platform)
                                    }
                                )

                                Tab.SETTINGS -> SettingsScreen(
                                    theme = theme,
                                    hapticsEnabled = hapticsOn,
                                    extendedAdvertising = extended,
                                    keepScreenOn = keepAwake,
                                    haptics = haptics,
                                    onThemeChange = { mode ->
                                        theme = mode
                                        prefs.theme = mode
                                    },
                                    onHapticsChange = { value ->
                                        hapticsOn = value
                                        prefs.haptics = value
                                        haptics.enabled = value
                                        if (value) haptics.confirm()
                                    },
                                    onExtendedChange = { value ->
                                        extended = value
                                        prefs.extendedAdvertising = value
                                        BleAdvertiser.extendedAdvertisingEnabled = value
                                    },
                                    onKeepScreenOnChange = { value ->
                                        keepAwake = value
                                        prefs.keepScreenOn = value
                                    },
                                    onResetPackets = { SpamEngine.resetPackets() }
                                )

                                Tab.ABOUT -> AboutScreen(
                                    state = updateState,
                                    haptics = haptics,
                                    onCheck = {
                                        haptics.tap()
                                        updateState = UpdateState.Checking
                                        scope.launch {
                                            val result = updateManager.check()
                                            updateState = result
                                            if (result is UpdateState.Available || result is UpdateState.UpToDate) {
                                                haptics.confirm()
                                            }
                                        }
                                    },
                                    onDownload = {
                                        val available = updateState as? UpdateState.Available ?: return@AboutScreen
                                        haptics.tap()
                                        updateState = UpdateState.Downloading(available.version, 0f)
                                        scope.launch {
                                            runCatching { updateManager.download(available) { progress ->
                                                updateState = UpdateState.Downloading(available.version, progress)
                                            } }.onSuccess { file ->
                                                updateState = UpdateState.Ready(available.version, file)
                                                haptics.confirm()
                                            }.onFailure { error ->
                                                updateState = UpdateState.Failed(
                                                    title = "Download failed",
                                                    message = error.message ?: "The download did not finish"
                                                )
                                            }
                                        }
                                    },
                                    onInstall = {
                                        val ready = updateState as? UpdateState.Ready ?: return@AboutScreen
                                        haptics.tap()
                                        runCatching { updateManager.install(ready.file) }
                                    },
                                    onOpenUrl = { url ->
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = route is Route.Home) {
                    BottomBar(
                        current = (route as? Route.Home)?.tab ?: Tab.SPAM,
                        onSelect = { selected ->
                            haptics.tap()
                            route = Route.Home(selected)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab == current
            val background by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "nav-bg"
            )
            val foreground by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.background
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "nav-fg"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(background)
                    .clickable { onSelect(tab) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = foreground,
                    modifier = Modifier.size(20.dp)
                )
                AnimatedVisibility(visible = selected) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = foreground,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExitPrompt(
    broadcasting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.onBackground, MaterialTheme.shapes.medium)
                .padding(20.dp)
        ) {
            Text(
                text = "Close BLE Spam?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (broadcasting) {
                    "Broadcasting is running. Closing the app stops every mode."
                } else {
                    "The app will close. You can reopen it from the launcher at any time."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                    text = "Stay",
                    filled = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                DialogButton(
                    text = "Close",
                    filled = true,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .then(
                if (filled) {
                    Modifier.background(MaterialTheme.colorScheme.onBackground)
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                }
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) {
                MaterialTheme.colorScheme.background
            } else {
                MaterialTheme.colorScheme.onBackground
            }
        )
    }
}
