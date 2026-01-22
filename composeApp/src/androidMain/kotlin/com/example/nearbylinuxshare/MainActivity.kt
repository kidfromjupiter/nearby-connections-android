package com.example.nearbylinuxshare

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nearbylinuxshare.R
import com.google.android.gms.nearby.connection.ConnectionType
import com.google.android.gms.nearby.connection.Strategy

class MainActivity : ComponentActivity() {
    private lateinit var nearbyManager: NearbyManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            // Permissions granted
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        nearbyManager = NearbyManager(this)

        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        permissionLauncher.launch(permissions.toTypedArray())

        setContent {
            enableEdgeToEdge()
            
            val state by nearbyManager.state.collectAsStateWithLifecycle()
            NearbyApp(
                state = state,
                onStartAdvertising = { nearbyManager.startAdvertising(it) },
                onStartDiscovery = { nearbyManager.startDiscovery() },
                onConnect = { nearbyManager.connectToEndpoint(it, state.config.deviceName) },
                onSendMessage = { nearbyManager.sendMessage(it) },
                onSendFile = { nearbyManager.sendFile(it) },
                onStop = { nearbyManager.stopAll() },
                onUpdateConfig = { nearbyManager.updateConfig(it) }
            )
        }
    }
}

private val robotoFlexFamily = FontFamily(
    Font(
        resId = R.font.roboto_flex,
        weight = FontWeight.W900
    ),
    Font(
        resId = R.font.roboto_flex,
        weight = FontWeight.W400
    )
)

@Composable
fun NearbyApp(
    state: NearbyState,
    onStartAdvertising: (String) -> Unit,
    onStartDiscovery: () -> Unit,
    onConnect: (Endpoint) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendFile: (Uri) -> Unit,
    onStop: () -> Unit,
    onUpdateConfig: (ConnectionConfig) -> Unit
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onSendFile(it) }
    }
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

    // Use dynamic color scheme based on device wallpaper
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) darkColorScheme() else lightColorScheme()
    }

    val appTypography = MaterialTheme.typography.copy(
        displayLarge = MaterialTheme.typography.displayLarge.copy(
            fontFamily = robotoFlexFamily,
            fontWeight = FontWeight.W900,
            fontSize = MaterialTheme.typography.displayLarge.fontSize * 1.15f
        ),
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(
            fontFamily = robotoFlexFamily,
            fontWeight = FontWeight.W900
        ),
        titleLarge = MaterialTheme.typography.titleLarge.copy(
            fontFamily = robotoFlexFamily,
            fontWeight = FontWeight.W700
        ),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = robotoFlexFamily,
            fontWeight = FontWeight.W400
        )
    )

    MaterialTheme(colorScheme = colorScheme, typography = appTypography) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(200f, 200f),
                                radius = 600f
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(900f, 1400f),
                                radius = 700f
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    val scrollState = rememberScrollState()
                    val headerFadeDistance = 180f
                    val showFloatingHeader by remember {
                        derivedStateOf { scrollState.value > headerFadeDistance }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(scrollState)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val headerAlpha = (1f - (scrollState.value / headerFadeDistance))
                                .coerceIn(0f, 1f)
                            Text(
                                "Nearby Linux",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = headerAlpha)
                            )
                            Text(
                                "Fast, local sharing without internet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f * headerAlpha)
                            )
                        }
                        }

                    Spacer(modifier = Modifier.height(16.dp))

                    StatusCard(state)

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.connectedEndpoint == null) {
                        if (state.isAdvertising) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        "Waiting for connection...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        if (state.isDiscovering) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Nearby Devices",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (state.discoveredEndpoints.isEmpty()) {
                                ElevatedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(28.dp),
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Text(
                                            "Searching...",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.discoveredEndpoints.forEach { endpoint ->
                                        ElevatedCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onConnect(endpoint) },
                                            shape = RoundedCornerShape(22.dp),
                                            colors = CardDefaults.elevatedCardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                        ) {
                                            ListItem(
                                                headlineContent = {
                                                    Text(
                                                        endpoint.name,
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                },
                                                supportingContent = {
                                                    Text(
                                                        "Tap to connect",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                },
                                                colors = ListItemDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Connected to ${state.connectedEndpoint.name}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        FilledTonalButton(
                            onClick = { filePickerLauncher.launch("*/*") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send File", style = MaterialTheme.typography.labelLarge)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        var messageText by remember { mutableStateOf("") }
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Message") },
                            placeholder = { Text("Type a message") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    onSendMessage(messageText)
                                    messageText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send Message", style = MaterialTheme.typography.labelLarge)
                        }

                        if (state.fileTransfers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "File Transfers",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.fileTransfers.values.forEach { transfer ->
                                    ElevatedCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(22.dp),
                                        colors = CardDefaults.elevatedCardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                transfer.fileName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            val progress = if (transfer.fileSize > 0) {
                                                transfer.bytesTransferred.toFloat() / transfer.fileSize.toFloat()
                                            } else 0f
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.fillMaxWidth(),
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                "${formatBytes(transfer.bytesTransferred)} / ${formatBytes(transfer.fileSize)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "Status: ${transfer.status}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        state.receivedMessage?.let {
                            Spacer(modifier = Modifier.height(16.dp))
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        "Received Message",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = onStop,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Disconnect", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingsPanel(
                        config = state.config,
                        onConfigUpdate = onUpdateConfig,
                        enabled = !state.isAdvertising && !state.isDiscovering && state.connectedEndpoint == null
                    )
                    Spacer(modifier = Modifier.height(96.dp))
                }
                if (state.connectedEndpoint == null) {
                    FloatingQuickActions(
                        isAdvertising = state.isAdvertising,
                        isDiscovering = state.isDiscovering,
                        onStartAdvertising = { onStartAdvertising(state.config.deviceName) },
                        onStartDiscovery = onStartDiscovery,
                        onStop = onStop,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            .zIndex(1f)
                    )
                }
                AnimatedVisibility(
                    visible = showFloatingHeader,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .zIndex(1f)
                ) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Nearby Linux",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

}

@Composable
fun StatusCard(state: NearbyState) {
    val (title, subtitle, containerColor, dotColor) = when {
        state.connectedEndpoint != null -> {
            Quad(
                "Connected",
                state.connectedEndpoint.name,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.primary
            )
        }
        state.isAdvertising -> {
            Quad(
                "Advertising",
                "Waiting for a nearby device",
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.tertiary
            )
        }
        state.isDiscovering -> {
            Quad(
                "Discovering",
                "Looking for devices nearby",
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.secondary
            )
        }
        else -> {
            Quad(
                "Ready",
                "Choose send or receive to begin",
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.primary
            )
        }
    }
    val contentColor = contentColorFor(containerColor)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.75f)
                )
            }
        }
    }
}

private data class Quad(
    val title: String,
    val subtitle: String,
    val containerColor: Color,
    val dotColor: Color
)

@Composable
fun SettingsPanel(config: ConnectionConfig, onConfigUpdate: (ConnectionConfig) -> Unit, enabled: Boolean) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Connection Settings", style = MaterialTheme.typography.titleLarge)
            Text(
                "Set these before advertising or discovery",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = config.deviceName,
                onValueChange = { onConfigUpdate(config.copy(deviceName = it)) },
                label = { Text("Device Name") },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            OutlinedTextField(
                value = config.serviceId,
                onValueChange = { onConfigUpdate(config.copy(serviceId = it)) },
                label = { Text("Service ID") },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            Text("Connection Strategy", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            
            Column {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = config.strategy == Strategy.P2P_STAR,
                        onClick = { 
                            onConfigUpdate(config.copy(strategy = Strategy.P2P_STAR))
                        },
                        enabled = enabled
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text("P2P_STAR (Recommended)", style = MaterialTheme.typography.bodyMedium)
                        Text("One-to-one, auto fallback", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = config.strategy == Strategy.P2P_CLUSTER,
                        onClick = { 
                            onConfigUpdate(config.copy(strategy = Strategy.P2P_CLUSTER))
                        },
                        enabled = enabled
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text("P2P_CLUSTER", style = MaterialTheme.typography.bodyMedium)
                        Text("One-to-many, mesh network", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = config.strategy == Strategy.P2P_POINT_TO_POINT,
                        onClick = { 
                            onConfigUpdate(config.copy(strategy = Strategy.P2P_POINT_TO_POINT))
                        },
                        enabled = enabled
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text("P2P_POINT_TO_POINT", style = MaterialTheme.typography.bodyMedium)
                        Text("Strict one-to-one", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Advertising Options", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))

            Column {
                ConnectionTypeOption(
                    title = "Balanced",
                    description = "Only change Wi-Fi or Bluetooth when needed",
                    selected = config.advertisingConnectionType == ConnectionType.BALANCED,
                    enabled = enabled
                ) {
                    onConfigUpdate(config.copy(advertisingConnectionType = ConnectionType.BALANCED))
                }
                ConnectionTypeOption(
                    title = "Disruptive",
                    description = "Allow changes to improve throughput",
                    selected = config.advertisingConnectionType == ConnectionType.DISRUPTIVE,
                    enabled = enabled
                ) {
                    onConfigUpdate(config.copy(advertisingConnectionType = ConnectionType.DISRUPTIVE))
                }
                ConnectionTypeOption(
                    title = "Non-disruptive",
                    description = "Do not change Wi-Fi or Bluetooth state",
                    selected = config.advertisingConnectionType == ConnectionType.NON_DISRUPTIVE,
                    enabled = enabled
                ) {
                    onConfigUpdate(config.copy(advertisingConnectionType = ConnectionType.NON_DISRUPTIVE))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OptionSwitch(
                title = "Low power advertising",
                description = "Use only low power mediums like BLE",
                checked = config.advertisingLowPower,
                enabled = enabled
            ) { onConfigUpdate(config.copy(advertisingLowPower = it)) }

            Spacer(modifier = Modifier.height(8.dp))

            OptionSwitch(
                title = "Legacy disruptive upgrade (deprecated)",
                description = "May disconnect Wi-Fi to optimize throughput",
                checked = config.advertisingDisruptiveUpgrade,
                enabled = enabled
            ) { onConfigUpdate(config.copy(advertisingDisruptiveUpgrade = it)) }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Discovery Options", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))

            OptionSwitch(
                title = "Low power discovery",
                description = "Use only low power mediums like BLE",
                checked = config.discoveryLowPower,
                enabled = enabled
            ) { onConfigUpdate(config.copy(discoveryLowPower = it)) }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun FloatingQuickActions(
    isAdvertising: Boolean,
    isDiscovering: Boolean,
    onStartAdvertising: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(8.dp)
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(28.dp)
            ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = onStartAdvertising,
                    enabled = !isAdvertising && !isDiscovering,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Receive")
                }
                FilledTonalButton(
                    onClick = onStartDiscovery,
                    enabled = !isAdvertising && !isDiscovering,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Send")
                }
            }
            if (isAdvertising || isDiscovering) {
                OutlinedButton(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Stop")
                }
            }
        }
    }
}

@Composable
private fun ConnectionTypeOption(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            enabled = enabled
        )
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OptionSwitch(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> "${bytes / (1024 * 1024 * 1024)} GB"
    }
}
