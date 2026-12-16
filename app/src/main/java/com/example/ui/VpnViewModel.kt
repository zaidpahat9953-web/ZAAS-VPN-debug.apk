package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IpCheckRepository
import com.example.data.UserVpnSettings
import com.example.data.VpnGateRepository
import com.example.data.VpnPreferencesRepository
import com.example.model.DnsPreset
import com.example.model.InstalledAppInfo
import com.example.model.IpInfo
import com.example.model.ServerSortOption
import com.example.model.VpnConnectionStatus
import com.example.model.VpnProtocolType
import com.example.model.VpnServer
import com.example.vpn.VpnEngineManager
import com.example.vpn.VpnEngineState
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VpnDashboardState(
    val allServers: List<VpnServer> = emptyList(),
    val filteredServers: List<VpnServer> = emptyList(),
    val availableCountries: List<Pair<String, String>> = emptyList(),
    val selectedServer: VpnServer? = null,
    val isLoadingServers: Boolean = false,
    val isPingingServers: Boolean = false,
    val serversError: String? = null,
    val serversUpdatedAtMs: Long = 0L,
    val serversFromCache: Boolean = false,
    val searchQuery: String = "",
    val selectedCountryCode: String? = null,
    val sortOption: ServerSortOption = ServerSortOption.RECOMMENDED,
    val baselineIpInfo: IpInfo = IpInfo(isChecking = true),
    val currentIpInfo: IpInfo = IpInfo(isChecking = true),
    val engine: VpnEngineState = VpnEngineState(),
    val settings: UserVpnSettings = UserVpnSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val statusBannerMessage: String? = null
)

class VpnViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = VpnPreferencesRepository(appContext)
    private val gateRepo = VpnGateRepository(appContext)
    private val ipRepo = IpCheckRepository()
    private val engineManager = VpnEngineManager(appContext, prefsRepo)

    private val _liveServers = MutableStateFlow<List<VpnServer>>(emptyList())
    private val _customServers = MutableStateFlow<List<VpnServer>>(emptyList())
    private val _selectedServerId = MutableStateFlow<String?>(null)
    private val _isLoadingServers = MutableStateFlow(false)
    private val _isPingingServers = MutableStateFlow(false)
    private val _serversError = MutableStateFlow<String?>(null)
    private val _serversUpdatedAtMs = MutableStateFlow(0L)
    private val _serversFromCache = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCountryCode = MutableStateFlow<String?>(null)
    private val _sortOption = MutableStateFlow(ServerSortOption.RECOMMENDED)
    private val _baselineIp = MutableStateFlow(IpInfo(isChecking = true))
    private val _currentIp = MutableStateFlow(IpInfo(isChecking = true))
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private var previousStatus: VpnConnectionStatus = VpnConnectionStatus.DISCONNECTED

    private val directoryFlow = combine(
        _customServers,
        _liveServers,
        _selectedServerId,
        _searchQuery,
        _selectedCountryCode,
        _sortOption
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val custom = values[0] as List<VpnServer>
        @Suppress("UNCHECKED_CAST")
        val live = values[1] as List<VpnServer>
        val selectedId = values[2] as String?
        val query = values[3] as String
        val countryCode = values[4] as String?
        val sort = values[5] as ServerSortOption

        val combined = custom + live
        val countries = combined
            .filter { !it.isCustomImported && it.countryShort.isNotBlank() }
            .groupBy { it.countryShort }
            .map { (code, list) -> code to list.first().countryLong }
            .sortedBy { it.second }

        val filtered = combined
            .filter { server ->
                val matchesCountry = countryCode == null ||
                    (countryCode == "CUSTOM" && server.isCustomImported) ||
                    server.countryShort.equals(countryCode, ignoreCase = true)
                val matchesQuery = query.isBlank() ||
                    server.countryLong.contains(query, ignoreCase = true) ||
                    server.countryShort.contains(query, ignoreCase = true) ||
                    server.ip.contains(query, ignoreCase = true) ||
                    server.hostName.contains(query, ignoreCase = true) ||
                    server.operatorName.contains(query, ignoreCase = true)
                matchesCountry && matchesQuery
            }
            .let { list ->
                when (sort) {
                    ServerSortOption.RECOMMENDED -> list.sortedWith(
                        compareByDescending<VpnServer> { it.isCustomImported }
                            .thenByDescending { it.score }
                    )
                    ServerSortOption.FASTEST -> list.sortedWith(
                        compareByDescending<VpnServer> { it.isCustomImported }
                            .thenByDescending { it.speedBps }
                    )
                    ServerSortOption.LOWEST_PING -> list.sortedWith(
                        compareByDescending<VpnServer> { it.isCustomImported }
                            .thenBy { it.effectivePingMs }
                    )
                }
            }

        val selected = combined.firstOrNull { it.id == selectedId } ?: combined.firstOrNull()
        DirectorySlice(combined, filtered, countries, selected)
    }

    private val metaFlow = combine<Any?, MetaSlice>(
        _isLoadingServers,
        _isPingingServers,
        _serversError,
        _serversUpdatedAtMs,
        _serversFromCache,
        _searchQuery,
        _selectedCountryCode,
        _sortOption
    ) { values ->
        MetaSlice(
            isLoadingServers = values[0] as Boolean,
            isPingingServers = values[1] as Boolean,
            serversError = values[2] as String?,
            serversUpdatedAtMs = values[3] as Long,
            serversFromCache = values[4] as Boolean,
            searchQuery = values[5] as String,
            selectedCountryCode = values[6] as String?,
            sortOption = values[7] as ServerSortOption
        )
    }

    val uiState: StateFlow<VpnDashboardState> = combine(
        directoryFlow,
        metaFlow,
        _baselineIp,
        _currentIp,
        engineManager.engineState,
        prefsRepo.settingsFlow,
        _installedApps,
        _isLoadingApps,
        _bannerMessage
    ) { values ->
        val dir = values[0] as DirectorySlice
        val meta = values[1] as MetaSlice
        val baseIp = values[2] as IpInfo
        val curIp = values[3] as IpInfo
        val eng = values[4] as VpnEngineState
        val settings = values[5] as UserVpnSettings
        @Suppress("UNCHECKED_CAST")
        val apps = values[6] as List<InstalledAppInfo>
        val loadingApps = values[7] as Boolean
        val banner = values[8] as String?

        VpnDashboardState(
            allServers = dir.all,
            filteredServers = dir.filtered,
            availableCountries = dir.countries,
            selectedServer = dir.selected,
            isLoadingServers = meta.isLoadingServers,
            isPingingServers = meta.isPingingServers,
            serversError = meta.serversError,
            serversUpdatedAtMs = meta.serversUpdatedAtMs,
            serversFromCache = meta.serversFromCache,
            searchQuery = meta.searchQuery,
            selectedCountryCode = meta.selectedCountryCode,
            sortOption = meta.sortOption,
            baselineIpInfo = baseIp,
            currentIpInfo = curIp,
            engine = eng,
            settings = settings,
            installedApps = apps,
            isLoadingApps = loadingApps,
            statusBannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = VpnDashboardState()
    )

    init {
        viewModelScope.launch {
            val saved = prefsRepo.settingsFlow.first()
            _selectedServerId.value = saved.selectedServerId
            _customServers.value = prefsRepo.loadCustomServers()
        }
        refreshServers(forceRefresh = false)
        refreshPublicIp(captureBaseline = true)
        observeConnectionTransitions()
    }

    private fun observeConnectionTransitions() {
        viewModelScope.launch {
            engineManager.engineState.collect { eng ->
                val cur = eng.status
                if (cur != previousStatus) {
                    if (cur == VpnConnectionStatus.CONNECTED) {
                        delay(1600L)
                        refreshPublicIp(captureBaseline = false)
                    } else if (cur == VpnConnectionStatus.DISCONNECTED &&
                        previousStatus == VpnConnectionStatus.CONNECTED
                    ) {
                        delay(900L)
                        refreshPublicIp(captureBaseline = true)
                    }
                    previousStatus = cur
                }
            }
        }
    }

    fun refreshServers(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _isLoadingServers.value = true
            _serversError.value = null
            val result = gateRepo.fetchLiveServers(forceRefresh = forceRefresh)
            _liveServers.value = result.servers
            _serversUpdatedAtMs.value = result.fetchedAtMs
            _serversFromCache.value = result.fromCache
            _serversError.value = result.errorMessage

            if (_selectedServerId.value == null && result.servers.isNotEmpty()) {
                val best = result.servers.first()
                _selectedServerId.value = best.id
                prefsRepo.saveSelectedServerId(best.id)
            }
            _isLoadingServers.value = false

            // If we loaded from cache initially, immediately try refreshing live in background
            if (!forceRefresh && result.fromCache) {
                val live = gateRepo.fetchLiveServers(forceRefresh = true)
                if (live.servers.isNotEmpty()) {
                    _liveServers.value = live.servers
                    _serversUpdatedAtMs.value = live.fetchedAtMs
                    _serversFromCache.value = live.fromCache
                    _serversError.value = live.errorMessage
                }
            }
        }
    }

    fun pingTopServers() {
        viewModelScope.launch {
            val snapshot = _liveServers.value
            if (snapshot.isEmpty()) return@launch
            _isPingingServers.value = true
            val latencies = gateRepo.measureLatencies(snapshot)
            _liveServers.update { list ->
                list.map { server ->
                    if (latencies.containsKey(server.id)) {
                        server.copy(measuredPingMs = latencies[server.id])
                    } else {
                        server
                    }
                }
            }
            _isPingingServers.value = false
        }
    }

    fun pingSingleServer(server: VpnServer) {
        viewModelScope.launch {
            val ms = gateRepo.measureTcpLatencyMs(server.ip, server.port)
            _liveServers.update { list ->
                list.map { if (it.id == server.id) it.copy(measuredPingMs = ms) else it }
            }
            if (ms != null) {
                engineManager.appendLog("TCP latency to ${server.ip}:${server.port} = ${ms}ms")
            } else {
                engineManager.appendLog("TCP probe timed out for ${server.ip}:${server.port}")
            }
        }
    }

    fun refreshPublicIp(captureBaseline: Boolean = false) {
        viewModelScope.launch {
            _currentIp.update { it.copy(isChecking = true, error = null) }
            if (captureBaseline) {
                _baselineIp.update { it.copy(isChecking = true, error = null) }
            }
            val info = ipRepo.fetchPublicIpInfo()
            _currentIp.value = info
            if (captureBaseline && engineManager.engineState.value.status != VpnConnectionStatus.CONNECTED) {
                _baselineIp.value = info
            }
            if (info.hasIp) {
                engineManager.appendLog("Public IP verified: ${info.ip} (${info.country.ifBlank { "Unknown" }})")
            } else if (info.error != null) {
                engineManager.appendLog("IP lookup failed: ${info.error}")
            }
        }
    }

    fun selectServer(server: VpnServer, connectImmediately: Boolean = false) {
        viewModelScope.launch {
            _selectedServerId.value = server.id
            prefsRepo.saveSelectedServerId(server.id)
            if (connectImmediately) {
                connectSelectedServer()
            }
        }
    }

    fun toggleConnection() {
        val status = engineManager.engineState.value.status
        when (status) {
            VpnConnectionStatus.CONNECTED, VpnConnectionStatus.CONNECTING -> {
                engineManager.disconnect()
            }
            VpnConnectionStatus.DISCONNECTED, VpnConnectionStatus.ERROR -> {
                connectSelectedServer()
            }
            VpnConnectionStatus.DISCONNECTING -> Unit
        }
    }

    fun connectSelectedServer() {
        viewModelScope.launch {
            val state = uiState.value
            val server = state.selectedServer
            if (server == null) {
                _bannerMessage.value = "Fetching live servers… please wait or import a .ovpn/.conf file"
                refreshServers(forceRefresh = true)
                return@launch
            }
            engineManager.connect(server, state.settings.dnsPreset)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCountryFilter(countryCode: String?) {
        _selectedCountryCode.value = countryCode
    }

    fun selectSortOption(option: ServerSortOption) {
        _sortOption.value = option
    }

    fun setDnsPreset(preset: DnsPreset) {
        viewModelScope.launch {
            prefsRepo.setDnsPreset(preset)
            engineManager.appendLog("DNS preset changed to ${preset.label}")
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoReconnect(enabled) }
    }

    fun setBypassLan(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBypassLan(enabled) }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val bypassed = prefsRepo.settingsFlow.first().bypassedPackages
            _installedApps.value = prefsRepo.loadInstalledLaunchableApps(bypassed)
            _isLoadingApps.value = false
        }
    }

    fun toggleBypassedApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleBypassedApp(packageName)
            val bypassed = prefsRepo.settingsFlow.first().bypassedPackages
            _installedApps.update { list ->
                list.map {
                    if (it.packageName == packageName) it.copy(isBypassed = bypassed.contains(packageName))
                    else it
                }
            }
        }
    }

    fun importConfigFromUri(uri: Uri) {
        viewModelScope.launch {
            val (fileName, content) = withContext(Dispatchers.IO) {
                val name = resolveFileName(appContext, uri) ?: "custom_profile"
                val text = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }.orEmpty()
                name to text
            }

            if (content.isBlank()) {
                _bannerMessage.value = "Selected file is empty or unreadable"
                return@launch
            }

            val trimmed = content.trim()
            val isWireGuard = trimmed.contains("[Interface]", ignoreCase = true) &&
                trimmed.contains("[Peer]", ignoreCase = true)
            val isOpenVpn = trimmed.contains("remote ", ignoreCase = true) &&
                (trimmed.contains("dev tun", ignoreCase = true) || trimmed.contains("<ca>", ignoreCase = true) || trimmed.contains("client", ignoreCase = true))

            if (!isWireGuard && !isOpenVpn) {
                _bannerMessage.value = "Unsupported profile. Choose a valid .ovpn or WireGuard .conf file."
                return@launch
            }

            val protocol = if (isWireGuard) VpnProtocolType.WIREGUARD else VpnProtocolType.OPENVPN
            val cleanTitle = fileName
                .removeSuffix(".ovpn")
                .removeSuffix(".conf")
                .ifBlank { "Custom ${protocol.label}" }

            val endpoint = extractEndpoint(trimmed, protocol)
            val customServer = VpnServer(
                id = "custom_${System.currentTimeMillis()}",
                hostName = cleanTitle,
                ip = endpoint.first,
                port = endpoint.second,
                transport = if (protocol == VpnProtocolType.WIREGUARD) "WG" else "OVPN",
                countryLong = cleanTitle,
                countryShort = "CUSTOM",
                pingMs = 0,
                speedBps = 0L,
                numSessions = 0,
                score = Long.MAX_VALUE,
                operatorName = "Imported ${protocol.label}",
                rawConfig = trimmed,
                protocolType = protocol,
                isCustomImported = true
            )

            prefsRepo.saveCustomServer(customServer)
            _customServers.value = prefsRepo.loadCustomServers()
            _selectedServerId.value = customServer.id
            prefsRepo.saveSelectedServerId(customServer.id)
            _bannerMessage.value = "Imported ${protocol.label} profile: $cleanTitle"
            engineManager.appendLog("Imported ${protocol.label} profile: $cleanTitle")
        }
    }

    fun deleteCustomServer(serverId: String) {
        viewModelScope.launch {
            prefsRepo.deleteCustomServer(serverId)
            _customServers.value = prefsRepo.loadCustomServers()
            if (_selectedServerId.value == serverId) {
                val fallback = _liveServers.value.firstOrNull()
                _selectedServerId.value = fallback?.id
                fallback?.let { prefsRepo.saveSelectedServerId(it.id) }
            }
        }
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        engineManager.shutdown()
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    private fun extractEndpoint(config: String, protocol: VpnProtocolType): Pair<String, Int> {
        if (protocol == VpnProtocolType.WIREGUARD) {
            val line = config.lineSequence().firstOrNull {
                it.trim().startsWith("Endpoint", ignoreCase = true)
            }
            val value = line?.substringAfter("=")?.trim().orEmpty()
            val host = value.substringBeforeLast(":", value).ifBlank { "WireGuard Peer" }
            val port = value.substringAfterLast(":", "51820").toIntOrNull() ?: 51820
            return host to port
        } else {
            val line = config.lineSequence().firstOrNull {
                it.trim().startsWith("remote ", ignoreCase = true)
            }
            val parts = line?.trim()?.split(Regex("\\s+")).orEmpty()
            val host = parts.getOrNull(1)?.ifBlank { "OpenVPN" } ?: "OpenVPN"
            val port = parts.getOrNull(2)?.toIntOrNull() ?: 1194
            return host to port
        }
    }

    private data class DirectorySlice(
        val all: List<VpnServer>,
        val filtered: List<VpnServer>,
        val countries: List<Pair<String, String>>,
        val selected: VpnServer?
    )

    private data class MetaSlice(
        val isLoadingServers: Boolean,
        val isPingingServers: Boolean,
        val serversError: String?,
        val serversUpdatedAtMs: Long,
        val serversFromCache: Boolean,
        val searchQuery: String,
        val selectedCountryCode: String?,
        val sortOption: ServerSortOption
    )
}
