package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.TurboShieldApp
import com.example.model.DnsPreset
import com.example.model.InstalledAppInfo
import com.example.model.VpnProtocolType
import com.example.model.VpnServer
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.vpnDataStore: DataStore<Preferences> by preferencesDataStore(name = "turboshield_prefs")

data class UserVpnSettings(
    val selectedServerId: String? = null,
    val dnsPreset: DnsPreset = DnsPreset.CLOUDFLARE,
    val autoReconnect: Boolean = true,
    val bypassLan: Boolean = true,
    val bypassedPackages: Set<String> = emptySet(),
    val lifetimeRxBytes: Long = 0L,
    val lifetimeTxBytes: Long = 0L
)

class VpnPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val DNS_PRESET = stringPreferencesKey("dns_preset")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val BYPASS_LAN = booleanPreferencesKey("bypass_lan")
        val BYPASSED_PACKAGES = stringSetPreferencesKey("bypassed_packages")
        val LIFETIME_RX_BYTES = longPreferencesKey("lifetime_rx_bytes")
        val LIFETIME_TX_BYTES = longPreferencesKey("lifetime_tx_bytes")
    }

    private val customProfilesFile = File(context.filesDir, "custom_profiles.json")

    val settingsFlow: Flow<UserVpnSettings> = context.vpnDataStore.data.map { prefs ->
        UserVpnSettings(
            selectedServerId = prefs[Keys.SELECTED_SERVER_ID],
            dnsPreset = DnsPreset.fromId(prefs[Keys.DNS_PRESET]),
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            bypassLan = prefs[Keys.BYPASS_LAN] ?: true,
            bypassedPackages = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet(),
            lifetimeRxBytes = prefs[Keys.LIFETIME_RX_BYTES] ?: 0L,
            lifetimeTxBytes = prefs[Keys.LIFETIME_TX_BYTES] ?: 0L
        )
    }

    suspend fun saveSelectedServerId(serverId: String) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SERVER_ID] = serverId
        }
    }

    suspend fun setDnsPreset(preset: DnsPreset) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.DNS_PRESET] = preset.id
        }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.AUTO_RECONNECT] = enabled
        }
    }

    suspend fun setBypassLan(enabled: Boolean) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.BYPASS_LAN] = enabled
        }
    }

    suspend fun toggleBypassedApp(packageName: String) {
        context.vpnDataStore.edit { prefs ->
            val current = prefs[Keys.BYPASSED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.BYPASSED_PACKAGES] = current
            TurboShieldApp.writeBypassPackages(context, current)
        }
    }

    suspend fun addTrafficBytes(rxDelta: Long, txDelta: Long) {
        if (rxDelta <= 0L && txDelta <= 0L) return
        context.vpnDataStore.edit { prefs ->
            val prevRx = prefs[Keys.LIFETIME_RX_BYTES] ?: 0L
            val prevTx = prefs[Keys.LIFETIME_TX_BYTES] ?: 0L
            prefs[Keys.LIFETIME_RX_BYTES] = prevRx + rxDelta.coerceAtLeast(0L)
            prefs[Keys.LIFETIME_TX_BYTES] = prevTx + txDelta.coerceAtLeast(0L)
        }
    }

    suspend fun loadCustomServers(): List<VpnServer> = withContext(Dispatchers.IO) {
        if (!customProfilesFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(customProfilesFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val proto = if (obj.optString("protocol") == VpnProtocolType.WIREGUARD.name) {
                        VpnProtocolType.WIREGUARD
                    } else {
                        VpnProtocolType.OPENVPN
                    }
                    add(
                        VpnServer(
                            id = obj.getString("id"),
                            hostName = obj.getString("name"),
                            ip = obj.optString("endpoint", "Custom"),
                            port = obj.optInt("port", 0),
                            transport = if (proto == VpnProtocolType.WIREGUARD) "WG" else obj.optString("transport", "OVPN"),
                            countryLong = obj.optString("name"),
                            countryShort = "CUSTOM",
                            pingMs = 0,
                            speedBps = 0L,
                            numSessions = 0,
                            score = Long.MAX_VALUE,
                            operatorName = "Imported Profile",
                            rawConfig = obj.getString("rawConfig"),
                            protocolType = proto,
                            isCustomImported = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCustomServer(server: VpnServer) = withContext(Dispatchers.IO) {
        val existing = loadCustomServers().filterNot { it.id == server.id } + server
        persistCustomList(existing)
    }

    suspend fun deleteCustomServer(serverId: String) = withContext(Dispatchers.IO) {
        val remaining = loadCustomServers().filterNot { it.id == serverId }
        persistCustomList(remaining)
    }

    private fun persistCustomList(list: List<VpnServer>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.hostName)
                    put("endpoint", s.ip)
                    put("port", s.port)
                    put("transport", s.transport)
                    put("protocol", s.protocolType.name)
                    put("rawConfig", s.rawConfig)
                }
            )
        }
        customProfilesFile.writeText(arr.toString())
    }

    suspend fun loadInstalledLaunchableApps(bypassed: Set<String>): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            resolveInfos
                .asSequence()
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = label,
                        isBypassed = bypassed.contains(pkg)
                    )
                }
                .distinctBy { it.packageName }
                .sortedWith(compareByDescending<InstalledAppInfo> { it.isBypassed }.thenBy { it.appName.lowercase() })
                .toList()
        }
}
