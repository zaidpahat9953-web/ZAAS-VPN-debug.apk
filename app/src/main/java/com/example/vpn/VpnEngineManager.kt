package com.example.vpn

import android.content.Context
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import com.example.ZaasVpnLogger
import com.example.data.VpnPreferencesRepository
import com.example.model.DnsPreset
import com.example.model.TrafficSample
import com.example.model.VpnConnectionStatus
import com.example.model.VpnProtocolType
import com.example.model.VpnServer
import com.tim.basevpn.vpn.api.CommandResult
import com.tim.basevpn.vpn.api.VpnConfig
import com.tim.basevpn.vpn.api.VpnLogger
import com.tim.basevpn.vpn.api.VpnProtocol
import com.tim.basevpn.vpn.api.VpnStateHolder
import com.tim.basevpn.vpn.api.VpnStateHolderShutdowns
import com.tim.basevpn.vpn.api.VpnUiState
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.File
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class VpnEngineState(
    val status: VpnConnectionStatus = VpnConnectionStatus.DISCONNECTED,
    val activeServer: VpnServer? = null,
    val connectedSinceElapsedMs: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val trafficHistory: List<TrafficSample> = emptyList(),
    val lastError: String? = null,
    val logs: List<String> = emptyList()
)

class VpnEngineManager(
    private val context: Context,
    private val prefsRepo: VpnPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _engineState = MutableStateFlow(VpnEngineState())
    val engineState: StateFlow<VpnEngineState> = _engineState.asStateFlow()

    private val holderMutex = Mutex()
    private var openVpnHolder: VpnStateHolder? = null
    private var openVpnObserverJob: Job? = null
    private var telemetryJob: Job? = null
    private val vpnLogger: VpnLogger = ZaasVpnLogger("TurboShield", VpnLogger.Level.INFO)

    private val wgBackend: GoBackend by lazy { GoBackend(context.applicationContext) }
    private var activeWgTunnel: WgTunnel? = null
    private var activeProtocol: VpnProtocolType? = null

    private var prevUidRxBytes: Long = 0L
    private var prevUidTxBytes: Long = 0L
    private var prevSampleElapsedMs: Long = 0L

    private class WgTunnel(
        private val tunnelName: String,
        private val onStateChanged: (Tunnel.State) -> Unit
    ) : Tunnel {
        override fun getName(): String = tunnelName
        override fun onStateChange(newState: Tunnel.State) {
            onStateChanged(newState)
        }
    }

    init {
        initOpenVpnHolder()
    }

    private fun initOpenVpnHolder() {
        scope.launch {
            val socketReady = withContext(Dispatchers.IO) {
                awaitEventsSocketFile(timeoutMs = 5_000L)
            }
            if (!socketReady) return@launch
            runCatching {
                ensureOpenVpnHolder()
                appendLog("OpenVPN3 engine ready")
            }.onFailure { err ->
                appendLog("OpenVPN init notice: ${err.localizedMessage}")
            }
        }
    }

    private suspend fun awaitEventsSocketFile(timeoutMs: Long): Boolean {
        // Give VpnWarmBindingController time to bind :openvpn onActivityStarted before probing
        delay(200L)
        val eventsSock = File(context.applicationContext.filesDir, VpnProtocol.OPENVPN.eventsSocketName)
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            if (eventsSock.exists()) {
                // Allow LocalServerSocket a brief moment after file creation to enter accept()
                delay(150L)
                return true
            }
            delay(80L)
        }
        return eventsSock.exists()
    }

    private suspend fun ensureOpenVpnHolder(): VpnStateHolder = holderMutex.withLock {
        openVpnHolder?.let { return it }
        val holder = withContext(Dispatchers.IO) {
            VpnStateHolder.createForProtocolAsync(
                context = context.applicationContext,
                protocol = VpnProtocol.OPENVPN,
                logger = vpnLogger
            )
        }
        openVpnHolder = holder
        observeOpenVpnState(holder)
        holder
    }

    private fun observeOpenVpnState(holder: VpnStateHolder) {
        openVpnObserverJob?.cancel()
        openVpnObserverJob = scope.launch {
            holder.state.collect { uiState ->
                if (activeProtocol != VpnProtocolType.OPENVPN) return@collect
                when (uiState) {
                    is VpnUiState.Connecting, is VpnUiState.Checking -> {
                        _engineState.update {
                            it.copy(status = VpnConnectionStatus.CONNECTING, lastError = null)
                        }
                    }
                    is VpnUiState.Connected -> {
                        val alreadyConnected = _engineState.value.status == VpnConnectionStatus.CONNECTED
                        val since = if (alreadyConnected && _engineState.value.connectedSinceElapsedMs > 0L) {
                            _engineState.value.connectedSinceElapsedMs
                        } else {
                            SystemClock.elapsedRealtime()
                        }
                        _engineState.update {
                            it.copy(
                                status = VpnConnectionStatus.CONNECTED,
                                connectedSinceElapsedMs = since,
                                lastError = null
                            )
                        }
                        if (!alreadyConnected) {
                            appendLog("OpenVPN tunnel connected (${_engineState.value.activeServer?.countryLong ?: "Relay"})")
                            startTelemetryLoop(VpnProtocolType.OPENVPN)
                        }
                    }
                    is VpnUiState.Disconnecting -> {
                        _engineState.update { it.copy(status = VpnConnectionStatus.DISCONNECTING) }
                    }
                    is VpnUiState.Disconnected -> {
                        stopTelemetryLoop()
                        val wasConnecting = _engineState.value.status == VpnConnectionStatus.CONNECTING
                        _engineState.update {
                            it.copy(
                                status = VpnConnectionStatus.DISCONNECTED,
                                connectedSinceElapsedMs = 0L,
                                elapsedSeconds = 0L,
                                downloadMbps = 0.0,
                                uploadMbps = 0.0
                            )
                        }
                        if (wasConnecting) {
                            appendLog("Relay handshake ended before tunnel established")
                        } else {
                            appendLog("OpenVPN tunnel disconnected")
                        }
                    }
                    is VpnUiState.ServiceUnavailable -> {
                        stopTelemetryLoop()
                        _engineState.update {
                            it.copy(
                                status = VpnConnectionStatus.ERROR,
                                lastError = "VPN background service unavailable"
                            )
                        }
                        appendLog("VPN service unavailable")
                    }
                }
            }
        }
    }

    fun connect(server: VpnServer, dnsPreset: DnsPreset) {
        scope.launch {
            // Stop any existing tunnel first if switching protocols
            if (_engineState.value.status == VpnConnectionStatus.CONNECTED ||
                _engineState.value.status == VpnConnectionStatus.CONNECTING
            ) {
                disconnectInternal()
                delay(350)
            }

            activeProtocol = server.protocolType
            _engineState.update {
                it.copy(
                    status = VpnConnectionStatus.CONNECTING,
                    activeServer = server,
                    connectedSinceElapsedMs = 0L,
                    elapsedSeconds = 0L,
                    sessionRxBytes = 0L,
                    sessionTxBytes = 0L,
                    downloadMbps = 0.0,
                    uploadMbps = 0.0,
                    trafficHistory = emptyList(),
                    lastError = null
                )
            }

            when (server.protocolType) {
                VpnProtocolType.OPENVPN -> connectOpenVpn(server, dnsPreset)
                VpnProtocolType.WIREGUARD -> connectWireGuard(server, dnsPreset)
            }
        }
    }

    private suspend fun connectOpenVpn(server: VpnServer, dnsPreset: DnsPreset) {
        appendLog("Connecting OpenVPN -> ${server.countryLong} (${server.ip}:${server.port} ${server.transport})")
        val holder = runCatching {
            ensureOpenVpnHolder()
        }.getOrElse { err ->
            _engineState.update {
                it.copy(
                    status = VpnConnectionStatus.ERROR,
                    lastError = err.localizedMessage ?: "Failed to initialize OpenVPN"
                )
            }
            return
        }

        val preparedConfig = prepareOpenVpnConfig(server.rawConfig, dnsPreset)
        when (val result = withContext(Dispatchers.IO) { holder.connect(VpnConfig(preparedConfig)) }) {
            is CommandResult.Accepted -> {
                appendLog("OpenVPN start accepted, negotiating TLS/data channel…")
            }
            is CommandResult.Rejected -> {
                val msg = result.detail?.toString() ?: result.reason.name
                appendLog("OpenVPN start rejected: $msg")
                _engineState.update {
                    it.copy(
                        status = VpnConnectionStatus.ERROR,
                        lastError = "Connection rejected: $msg"
                    )
                }
            }
        }
    }

    private suspend fun connectWireGuard(server: VpnServer, dnsPreset: DnsPreset) {
        appendLog("Connecting WireGuard -> ${server.hostName}")
        withContext(Dispatchers.IO) {
            runCatching {
                val effectiveConf = applyDnsToWireGuardConfig(server.rawConfig, dnsPreset)
                val parsedConfig = Config.parse(BufferedReader(StringReader(effectiveConf)))
                val tunnel = WgTunnel("turboshield_wg") { newState ->
                    if (newState == Tunnel.State.UP) {
                        _engineState.update {
                            it.copy(
                                status = VpnConnectionStatus.CONNECTED,
                                connectedSinceElapsedMs = SystemClock.elapsedRealtime(),
                                lastError = null
                            )
                        }
                        appendLog("WireGuard tunnel UP")
                        startTelemetryLoop(VpnProtocolType.WIREGUARD)
                    } else if (newState == Tunnel.State.DOWN) {
                        stopTelemetryLoop()
                        _engineState.update {
                            it.copy(
                                status = VpnConnectionStatus.DISCONNECTED,
                                connectedSinceElapsedMs = 0L,
                                elapsedSeconds = 0L,
                                downloadMbps = 0.0,
                                uploadMbps = 0.0
                            )
                        }
                        appendLog("WireGuard tunnel DOWN")
                    }
                }
                activeWgTunnel = tunnel
                wgBackend.setState(tunnel, Tunnel.State.UP, parsedConfig)
            }.onFailure { err ->
                appendLog("WireGuard error: ${err.localizedMessage}")
                _engineState.update {
                    it.copy(
                        status = VpnConnectionStatus.ERROR,
                        lastError = err.localizedMessage ?: "Invalid WireGuard configuration"
                    )
                }
            }
        }
    }

    fun disconnect() {
        scope.launch {
            disconnectInternal()
        }
    }

    private suspend fun disconnectInternal() {
        _engineState.update { it.copy(status = VpnConnectionStatus.DISCONNECTING) }
        stopTelemetryLoop()
        when (activeProtocol) {
            VpnProtocolType.WIREGUARD -> {
                val tunnel = activeWgTunnel
                if (tunnel != null) {
                    withContext(Dispatchers.IO) {
                        runCatching { wgBackend.setState(tunnel, Tunnel.State.DOWN, null) }
                    }
                }
                _engineState.update {
                    it.copy(
                        status = VpnConnectionStatus.DISCONNECTED,
                        connectedSinceElapsedMs = 0L,
                        elapsedSeconds = 0L,
                        downloadMbps = 0.0,
                        uploadMbps = 0.0
                    )
                }
            }
            else -> {
                runCatching {
                    withContext(Dispatchers.IO) {
                        openVpnHolder?.disconnect()
                    }
                }
            }
        }
    }

    private fun startTelemetryLoop(protocol: VpnProtocolType) {
        telemetryJob?.cancel()
        val uid = Process.myUid()
        prevUidRxBytes = TrafficStats.getUidRxBytes(uid).takeIf { it >= 0 } ?: 0L
        prevUidTxBytes = TrafficStats.getUidTxBytes(uid).takeIf { it >= 0 } ?: 0L
        prevSampleElapsedMs = SystemClock.elapsedRealtime()
        var prevWgRx = 0L
        var prevWgTx = 0L

        telemetryJob = scope.launch {
            while (isActive && _engineState.value.status == VpnConnectionStatus.CONNECTED) {
                delay(1000L)
                val nowMs = SystemClock.elapsedRealtime()
                val dtSec = ((nowMs - prevSampleElapsedMs).coerceAtLeast(250L)) / 1000.0
                prevSampleElapsedMs = nowMs

                var rxDelta = 0L
                var txDelta = 0L

                if (protocol == VpnProtocolType.WIREGUARD && activeWgTunnel != null) {
                    val stats = withContext(Dispatchers.IO) {
                        runCatching { wgBackend.getStatistics(activeWgTunnel!!) }.getOrNull()
                    }
                    if (stats != null) {
                        val totalRx = stats.totalRx()
                        val totalTx = stats.totalTx()
                        rxDelta = if (prevWgRx == 0L) 0L else (totalRx - prevWgRx).coerceAtLeast(0L)
                        txDelta = if (prevWgTx == 0L) 0L else (totalTx - prevWgTx).coerceAtLeast(0L)
                        prevWgRx = totalRx
                        prevWgTx = totalTx
                    }
                } else {
                    val curRx = TrafficStats.getUidRxBytes(uid).takeIf { it >= 0 } ?: prevUidRxBytes
                    val curTx = TrafficStats.getUidTxBytes(uid).takeIf { it >= 0 } ?: prevUidTxBytes
                    rxDelta = (curRx - prevUidRxBytes).coerceAtLeast(0L)
                    txDelta = (curTx - prevUidTxBytes).coerceAtLeast(0L)
                    prevUidRxBytes = curRx
                    prevUidTxBytes = curTx
                }

                val dlMbps = (rxDelta * 8.0) / (dtSec * 1_000_000.0)
                val ulMbps = (txDelta * 8.0) / (dtSec * 1_000_000.0)

                val startedAt = _engineState.value.connectedSinceElapsedMs
                val elapsedSec = if (startedAt > 0L) ((nowMs - startedAt) / 1000L).coerceAtLeast(0L) else 0L

                _engineState.update { state ->
                    val newHistory = (state.trafficHistory + TrafficSample(System.currentTimeMillis(), dlMbps, ulMbps))
                        .takeLast(60)
                    state.copy(
                        elapsedSeconds = elapsedSec,
                        downloadMbps = dlMbps,
                        uploadMbps = ulMbps,
                        sessionRxBytes = state.sessionRxBytes + rxDelta,
                        sessionTxBytes = state.sessionTxBytes + txDelta,
                        trafficHistory = newHistory
                    )
                }

                if (rxDelta > 0L || txDelta > 0L) {
                    launch(Dispatchers.IO) {
                        prefsRepo.addTrafficBytes(rxDelta, txDelta)
                    }
                }
            }
        }
    }

    private fun stopTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = null
    }

    private fun prepareOpenVpnConfig(rawConfig: String, dnsPreset: DnsPreset): String {
        val sb = StringBuilder(rawConfig.trimEnd())
        val lower = rawConfig.lowercase(Locale.ROOT)

        // Ensure OpenVPN3 can negotiate AES-128-CBC / GCM cleanly with VPNGate nodes
        if (!lower.contains("data-ciphers")) {
            sb.append("\ndata-ciphers AES-256-GCM:AES-128-GCM:AES-128-CBC")
        }
        if (!lower.contains("redirect-gateway")) {
            sb.append("\nredirect-gateway def1 bypass-dhcp")
        }
        if (dnsPreset.primaryDns != null) {
            sb.append("\ndhcp-option DNS ${dnsPreset.primaryDns}")
            dnsPreset.secondaryDns?.let { sb.append("\ndhcp-option DNS $it") }
        }
        return sb.toString()
    }

    private fun applyDnsToWireGuardConfig(rawConfig: String, dnsPreset: DnsPreset): String {
        val dns = dnsPreset.primaryDns ?: return rawConfig
        val lines = rawConfig.lines().toMutableList()
        val hasDns = lines.any { it.trim().startsWith("DNS", ignoreCase = true) }
        if (!hasDns) {
            val ifaceIndex = lines.indexOfFirst { it.trim().equals("[Interface]", ignoreCase = true) }
            if (ifaceIndex >= 0) {
                val dnsValue = listOfNotNull(dns, dnsPreset.secondaryDns).joinToString(", ")
                lines.add(ifaceIndex + 1, "DNS = $dnsValue")
            }
        }
        return lines.joinToString("\n")
    }

    fun appendLog(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val line = "[$time] $message"
        _engineState.update { state ->
            state.copy(logs = (state.logs + line).takeLast(80))
        }
    }

    fun shutdown() {
        stopTelemetryLoop()
        openVpnObserverJob?.cancel()
        openVpnHolder?.let { holder ->
            runCatching { VpnStateHolderShutdowns.shutdown(holder) }
        }
        openVpnHolder = null
        scope.cancel()
    }
}
