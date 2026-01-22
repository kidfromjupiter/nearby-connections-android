package com.example.nearbylinuxshare

import android.content.Context
import android.net.Uri
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionType
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Endpoint(val id: String, val name: String)

data class FileTransfer(
    val payloadId: Long,
    val fileName: String,
    val fileSize: Long,
    val bytesTransferred: Long = 0,
    val status: TransferStatus = TransferStatus.IN_PROGRESS
)

enum class TransferStatus {
    IN_PROGRESS, SUCCESS, FAILURE, CANCELED
}

data class ConnectionLog(
    val timestamp: String,
    val message: String,
    val type: LogType = LogType.INFO
)

enum class LogType {
    INFO, SUCCESS, ERROR, WARNING
}

data class ConnectionConfig(
    val strategy: Strategy = Strategy.P2P_STAR,
    val serviceId: String = "com.example.nearbylinuxshare.SERVICE_ID",
    val deviceName: String = "Unknown Device",
    val advertisingLowPower: Boolean = false,
    val discoveryLowPower: Boolean = false,
    val advertisingConnectionType: Int = ConnectionType.BALANCED,
    val advertisingDisruptiveUpgrade: Boolean = true
)

data class NearbyState(
    val isAdvertising: Boolean = false,
    val isDiscovering: Boolean = false,
    val discoveredEndpoints: List<Endpoint> = emptyList(),
    val connectedEndpoint: Endpoint? = null,
    val receivedMessage: String? = null,
    val fileTransfers: Map<Long, FileTransfer> = emptyMap(),
    val receivedFiles: List<File> = emptyList(),
    val logs: List<ConnectionLog> = emptyList(),
    val config: ConnectionConfig = ConnectionConfig()
)

class NearbyManager(private val context: Context) {
    private val connectionsClient = Nearby.getConnectionsClient(context)
    private val prefs = context.getSharedPreferences("nearby_config", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(NearbyState(config = loadConfig()))
    val state: StateFlow<NearbyState> = _state.asStateFlow()
    
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    
    private fun addLog(message: String, type: LogType = LogType.INFO) {
        val timestamp = timeFormat.format(Date())
        val log = ConnectionLog(timestamp, message, type)
        _state.update { 
            it.copy(logs = (it.logs + log).takeLast(100)) // Keep last 100 logs
        }
    }
    
    fun updateConfig(config: ConnectionConfig) {
        _state.update { it.copy(config = config) }
        saveConfig(config)
        addLog(
            "Config updated - Strategy: ${getStrategyName(config.strategy)}, " +
                "Service ID: ${config.serviceId}, " +
                "Adv low power: ${config.advertisingLowPower}, " +
                "Disc low power: ${config.discoveryLowPower}, " +
                "Connection type: ${getConnectionTypeName(config.advertisingConnectionType)}",
            LogType.INFO
        )
    }

    private fun getStrategyName(strategy: Strategy): String {
        return when (strategy) {
            Strategy.P2P_STAR -> "P2P_STAR"
            Strategy.P2P_CLUSTER -> "P2P_CLUSTER"
            Strategy.P2P_POINT_TO_POINT -> "P2P_POINT_TO_POINT"
            else -> "UNKNOWN"
        }
    }

    private fun parseStrategy(value: String): Strategy {
        return when (value) {
            "P2P_CLUSTER" -> Strategy.P2P_CLUSTER
            "P2P_POINT_TO_POINT" -> Strategy.P2P_POINT_TO_POINT
            else -> Strategy.P2P_STAR
        }
    }

    private fun getConnectionTypeName(connectionType: Int): String {
        return when (connectionType) {
            ConnectionType.BALANCED -> "BALANCED"
            ConnectionType.DISRUPTIVE -> "DISRUPTIVE"
            ConnectionType.NON_DISRUPTIVE -> "NON_DISRUPTIVE"
            else -> "UNKNOWN"
        }
    }

    private fun loadConfig(): ConnectionConfig {
        val defaultConfig = ConnectionConfig()
        return ConnectionConfig(
            strategy = parseStrategy(prefs.getString("strategy", null) ?: getStrategyName(defaultConfig.strategy)),
            serviceId = prefs.getString("serviceId", defaultConfig.serviceId) ?: defaultConfig.serviceId,
            deviceName = prefs.getString("deviceName", defaultConfig.deviceName) ?: defaultConfig.deviceName,
            advertisingLowPower = prefs.getBoolean("advertisingLowPower", defaultConfig.advertisingLowPower),
            discoveryLowPower = prefs.getBoolean("discoveryLowPower", defaultConfig.discoveryLowPower),
            advertisingConnectionType = prefs.getInt("advertisingConnectionType", defaultConfig.advertisingConnectionType),
            advertisingDisruptiveUpgrade = prefs.getBoolean(
                "advertisingDisruptiveUpgrade",
                defaultConfig.advertisingDisruptiveUpgrade
            )
        )
    }

    private fun saveConfig(config: ConnectionConfig) {
        prefs.edit()
            .putString("strategy", getStrategyName(config.strategy))
            .putString("serviceId", config.serviceId)
            .putString("deviceName", config.deviceName)
            .putBoolean("advertisingLowPower", config.advertisingLowPower)
            .putBoolean("discoveryLowPower", config.discoveryLowPower)
            .putInt("advertisingConnectionType", config.advertisingConnectionType)
            .putBoolean("advertisingDisruptiveUpgrade", config.advertisingDisruptiveUpgrade)
            .apply()
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            addLog("Connection initiated with ${info.endpointName}", LogType.INFO)
            connectionsClient.acceptConnection(endpointId, payloadCallback)
                .addOnSuccessListener {
                    addLog("Accepted connection from ${info.endpointName}", LogType.SUCCESS)
                }
                .addOnFailureListener { e ->
                    addLog("Failed to accept connection: ${e.message}", LogType.ERROR)
                }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                val endpoint = _state.value.discoveredEndpoints.find { it.id == endpointId }
                    ?: Endpoint(endpointId, "Unknown")
                addLog("Connected to ${endpoint.name}", LogType.SUCCESS)
                _state.update { it.copy(connectedEndpoint = endpoint, isAdvertising = false, isDiscovering = false) }
                connectionsClient.stopAdvertising()
                connectionsClient.stopDiscovery()
            } else {
                addLog("Connection failed: ${result.status.statusMessage}", LogType.ERROR)
            }
        }

        override fun onDisconnected(endpointId: String) {
            addLog("Disconnected from endpoint", LogType.WARNING)
            _state.update { it.copy(connectedEndpoint = null) }
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.BYTES -> {
                    val message = String(payload.asBytes()!!)
                    addLog("Received message: ${message.take(30)}${if(message.length > 30) "..." else ""}", LogType.INFO)
                    _state.update { it.copy(receivedMessage = message) }
                }
                Payload.Type.FILE -> {
                    val filePayload = payload.asFile()
                    filePayload?.let { file ->
                        val fileName = file.asUri()?.lastPathSegment ?: "unknown"
                        addLog("Receiving file: $fileName", LogType.INFO)
                        val transfer = FileTransfer(
                            payloadId = payload.id,
                            fileName = fileName,
                            fileSize = file.size
                        )
                        _state.update { 
                            it.copy(fileTransfers = it.fileTransfers + (payload.id to transfer)) 
                        }
                    }
                }
                Payload.Type.STREAM -> {
                    addLog("Received stream payload", LogType.INFO)
                }
                else -> {}
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.payloadId in _state.value.fileTransfers) {
                val currentTransfer = _state.value.fileTransfers[update.payloadId]
                currentTransfer?.let { transfer ->
                    val updatedTransfer = transfer.copy(
                        bytesTransferred = update.bytesTransferred,
                        status = when (update.status) {
                            PayloadTransferUpdate.Status.SUCCESS -> {
                                addLog("File transfer completed: ${transfer.fileName}", LogType.SUCCESS)
                                TransferStatus.SUCCESS
                            }
                            PayloadTransferUpdate.Status.FAILURE -> {
                                addLog("File transfer failed: ${transfer.fileName}", LogType.ERROR)
                                TransferStatus.FAILURE
                            }
                            PayloadTransferUpdate.Status.CANCELED -> {
                                addLog("File transfer canceled: ${transfer.fileName}", LogType.WARNING)
                                TransferStatus.CANCELED
                            }
                            else -> TransferStatus.IN_PROGRESS
                        }
                    )
                    _state.update { 
                        it.copy(fileTransfers = it.fileTransfers + (update.payloadId to updatedTransfer))
                    }
                }
            }
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val endpoint = Endpoint(endpointId, info.endpointName)
            addLog("Found device: ${info.endpointName}", LogType.SUCCESS)
            _state.update { it.copy(discoveredEndpoints = it.discoveredEndpoints + endpoint) }
        }

        override fun onEndpointLost(endpointId: String) {
            val lostEndpoint = _state.value.discoveredEndpoints.find { it.id == endpointId }
            lostEndpoint?.let {
                addLog("Lost device: ${it.name}", LogType.WARNING)
            }
            _state.update { it.copy(discoveredEndpoints = it.discoveredEndpoints.filter { it.id != endpointId }) }
        }
    }

    fun startAdvertising(userName: String) {
        val config = _state.value.config
        addLog("Starting advertising as $userName with ${getStrategyName(config.strategy)}", LogType.INFO)
        val options = AdvertisingOptions.Builder()
            .setStrategy(config.strategy)
            .setLowPower(config.advertisingLowPower)
            .setConnectionType(config.advertisingConnectionType)
            .setDisruptiveUpgrade(config.advertisingDisruptiveUpgrade)
            .build()
        connectionsClient.startAdvertising(userName, config.serviceId, connectionLifecycleCallback, options)
            .addOnSuccessListener { 
                addLog("Advertising started successfully", LogType.SUCCESS)
                _state.update { it.copy(isAdvertising = true) } 
            }
            .addOnFailureListener { e ->
                addLog("Failed to start advertising: ${e.message}", LogType.ERROR)
            }
    }

    fun startDiscovery() {
        val config = _state.value.config
        addLog("Starting discovery with ${getStrategyName(config.strategy)}", LogType.INFO)
        val options = DiscoveryOptions.Builder()
            .setStrategy(config.strategy)
            .setLowPower(config.discoveryLowPower)
            .build()
        connectionsClient.startDiscovery(config.serviceId, endpointDiscoveryCallback, options)
            .addOnSuccessListener { 
                addLog("Discovery started successfully", LogType.SUCCESS)
                _state.update { it.copy(isDiscovering = true, discoveredEndpoints = emptyList()) } 
            }
            .addOnFailureListener { e ->
                addLog("Failed to start discovery: ${e.message}", LogType.ERROR)
            }
    }

    fun connectToEndpoint(endpoint: Endpoint, userName: String) {
        addLog("Connecting to ${endpoint.name}", LogType.INFO)
        connectionsClient.requestConnection(userName, endpoint.id, connectionLifecycleCallback)
            .addOnFailureListener { e ->
                addLog("Failed to request connection: ${e.message}", LogType.ERROR)
            }
    }

    fun sendMessage(message: String) {
        val connectedId = _state.value.connectedEndpoint?.id ?: return
        addLog("Sending message", LogType.INFO)
        val payload = Payload.fromBytes(message.toByteArray())
        connectionsClient.sendPayload(connectedId, payload)
            .addOnSuccessListener {
                addLog("Message sent successfully", LogType.SUCCESS)
            }
            .addOnFailureListener { e ->
                addLog("Failed to send message: ${e.message}", LogType.ERROR)
            }
    }

    fun sendFile(uri: Uri) {
        val connectedId = _state.value.connectedEndpoint?.id ?: return
        try {
            val fileName = getFileName(uri)
            addLog("Sending file: $fileName", LogType.INFO)
            
            val filePayload = Payload.fromFile(context.contentResolver.openFileDescriptor(uri, "r")!!)
            connectionsClient.sendPayload(connectedId, filePayload)
                .addOnSuccessListener {
                    addLog("File payload sent: $fileName", LogType.SUCCESS)
                }
                .addOnFailureListener { e ->
                    addLog("Failed to send file: ${e.message}", LogType.ERROR)
                }
            
            // Send filename as metadata
            val metadataPayload = Payload.fromBytes("FILE:$fileName".toByteArray())
            connectionsClient.sendPayload(connectedId, metadataPayload)
            
            // Track outgoing transfer
            val transfer = FileTransfer(
                payloadId = filePayload.id,
                fileName = fileName,
                fileSize = getFileSize(uri)
            )
            _state.update { 
                it.copy(fileTransfers = it.fileTransfers + (filePayload.id to transfer))
            }
        } catch (e: Exception) {
            addLog("Error sending file: ${e.message}", LogType.ERROR)
            e.printStackTrace()
        }
    }

    private fun getFileName(uri: Uri): String {
        var fileName = "unknown"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            fileName = cursor.getString(nameIndex)
        }
        return fileName
    }

    private fun getFileSize(uri: Uri): Long {
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
            cursor.moveToFirst()
            size = cursor.getLong(sizeIndex)
        }
        return size
    }

    fun stopAll() {
        addLog("Stopping all connections", LogType.INFO)
        connectionsClient.stopAllEndpoints()
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        val currentLogs = _state.value.logs
        val currentConfig = _state.value.config
        _state.update { NearbyState(logs = currentLogs, config = currentConfig) }
        addLog("All connections stopped", LogType.WARNING)
    }
    
    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }
}
