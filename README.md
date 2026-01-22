# Nearby Quick Share

A Quick Share-like application for Android using Jetpack Compose, Kotlin Multiplatform, and Google's Nearby Connections API.

## Features

✨ **File Sharing**: Send any file type to nearby devices
📱 **Text Messaging**: Send text messages between connected devices
🔍 **Device Discovery**: Automatically discover nearby devices
📊 **Transfer Progress**: Real-time file transfer progress tracking
🎨 **Modern UI**: Built with Jetpack Compose and Material 3

## Technology Stack

- **Kotlin Multiplatform**: Cross-platform codebase architecture
- **Jetpack Compose**: Modern declarative UI framework
- **Nearby Connections API**: Google Play Services for peer-to-peer connectivity
- **Material 3**: Modern Material Design components

## How It Works

The app uses Google's Nearby Connections API which leverages:
- **Bluetooth**: For device discovery and data transfer
- **Wi-Fi Direct**: For high-speed file transfers
- **BLE (Bluetooth Low Energy)**: For efficient advertising

### Connection Strategy

Uses **P2P_STAR** strategy which allows:
- One-to-one connections
- Automatic fallback between Bluetooth and Wi-Fi
- Optimized for file sharing scenarios

## Usage

### Receiving Files

1. Open the app on the receiving device
2. Tap **"Receive"** to start advertising
3. Wait for a sender to connect
4. Accept the connection
5. Files will be automatically received

### Sending Files

1. Open the app on the sending device
2. Tap **"Send"** to discover nearby devices
3. Select the device you want to send to from the list
4. Once connected, tap **"Send File"** to pick a file
5. Or type a message and tap **"Send Message"**

## Permissions

The app requires the following permissions:

### Location (Required for Bluetooth scanning)
- `ACCESS_FINE_LOCATION`
- `ACCESS_COARSE_LOCATION`

### Bluetooth (Android 12+)
- `BLUETOOTH_ADVERTISE`
- `BLUETOOTH_CONNECT`
- `BLUETOOTH_SCAN`

### Wi-Fi (Android 13+)
- `NEARBY_WIFI_DEVICES`

### Storage
- `READ_EXTERNAL_STORAGE` (Android 12 and below)
- `READ_MEDIA_IMAGES` (Android 13+)
- `READ_MEDIA_VIDEO` (Android 13+)
- `READ_MEDIA_AUDIO` (Android 13+)

## Project Structure

```
NearbyLinuxShare/
├── composeApp/
│   └── src/
│       ├── androidMain/
│       │   ├── kotlin/
│       │   │   ├── MainActivity.kt       # Main Activity with UI
│       │   │   ├── NearbyManager.kt      # Nearby Connections logic
│       │   │   └── Platform.android.kt
│       │   ├── AndroidManifest.xml
│       │   └── res/
│       ├── commonMain/
│       │   └── kotlin/
│       │       └── App.kt                # Common UI components
│       └── jvmMain/
│           └── kotlin/
│               └── main.kt               # Desktop entry point
├── build.gradle.kts
└── settings.gradle.kts
```

## Key Components

### NearbyManager

Handles all Nearby Connections API interactions:
- **Advertising**: Makes device discoverable
- **Discovery**: Finds nearby devices
- **Connection Management**: Establishes and maintains connections
- **Data Transfer**: Sends/receives files and messages
- **State Management**: Tracks connection state using Kotlin Flow

### MainActivity

Provides the Compose UI:
- Device list
- Connection status
- File picker integration
- Transfer progress
- Message input

### State Management

Uses Kotlin StateFlow for reactive state updates:
```kotlin
data class NearbyState(
    val isAdvertising: Boolean,
    val isDiscovering: Boolean,
    val discoveredEndpoints: List<Endpoint>,
    val connectedEndpoint: Endpoint?,
    val receivedMessage: String?,
    val fileTransfers: Map<Long, FileTransfer>
)
```

## Build and Run

### Android Application

Build the debug APK:
```bash
./gradlew :composeApp:assembleDebug
```

Install on device:
```bash
./gradlew :composeApp:installDebug
```

### Desktop (JVM) Application

Run the desktop version:
```bash
./gradlew :composeApp:run
```

Note: Nearby Connections API is Android-only, so desktop version has limited functionality.

## Development Notes

### Testing

For testing, you need:
- Two Android devices with Google Play Services
- Bluetooth and Location enabled on both devices
- Permissions granted

### Limitations

- **Range**: Typically 100m (Bluetooth) or longer with Wi-Fi Direct
- **Android Only**: Nearby Connections API requires Google Play Services
- **One-to-One**: Current implementation supports single connection
- **Battery**: Active discovery/advertising consumes battery

### Future Enhancements

- [ ] Multiple file selection
- [ ] Compression for large files
- [ ] Encryption for secure transfers
- [ ] Resume interrupted transfers
- [ ] Transfer history
- [ ] Contact-based device naming
- [ ] Background transfers
- [ ] Multi-device support (P2P_CLUSTER strategy)

## Security Considerations

- Files are transferred directly between devices (no server)
- Connection requires explicit user acceptance
- Data is encrypted in transit (handled by Nearby Connections)
- No data is stored in the cloud

## License

This is a Kotlin Multiplatform project template. Customize as needed.

## Learn More

- [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
- [Nearby Connections API](https://developers.google.com/nearby/connections/overview)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Material 3](https://m3.material.io/)

---

**Note**: This application is a demonstration of the Nearby Connections API and should be enhanced with proper error handling, security measures, and UX improvements before production use.
