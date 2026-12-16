package com.example.model

enum class VpnProtocolType(val label: String) {
    OPENVPN("OpenVPN"),
    WIREGUARD("WireGuard")
}

enum class VpnConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}

enum class DnsPreset(
    val id: String,
    val label: String,
    val primaryDns: String?,
    val secondaryDns: String?,
    val subtitle: String
) {
    SERVER_DEFAULT("server", "Server Default", null, null, "Use DNS pushed by the VPN gateway"),
    CLOUDFLARE("cloudflare", "Cloudflare DNS", "1.1.1.1", "1.0.0.1", "1.1.1.1 • Fast privacy resolver"),
    GOOGLE("google", "Google Public DNS", "8.8.8.8", "8.8.4.4", "8.8.8.8 • Global anycast resolver"),
    QUAD9("quad9", "Quad9 Secure DNS", "9.9.9.9", "149.112.112.112", "9.9.9.9 • Threat-blocking DNS");

    companion object {
        fun fromId(id: String?): DnsPreset = entries.firstOrNull { it.id == id } ?: SERVER_DEFAULT
    }
}

enum class ServerSortOption(val label: String) {
    RECOMMENDED("Best Score"),
    FASTEST("Fastest"),
    LOWEST_PING("Lowest Ping")
}

data class VpnServer(
    val id: String,
    val hostName: String,
    val ip: String,
    val port: Int,
    val transport: String,
    val countryLong: String,
    val countryShort: String,
    val pingMs: Int,
    val speedBps: Long,
    val numSessions: Int,
    val score: Long,
    val operatorName: String,
    val rawConfig: String,
    val protocolType: VpnProtocolType = VpnProtocolType.OPENVPN,
    val isCustomImported: Boolean = false,
    val measuredPingMs: Int? = null
) {
    val displaySpeedMbps: Double
        get() = speedBps / 1_000_000.0

    val effectivePingMs: Int
        get() = measuredPingMs ?: pingMs

    val signalBars: Int
        get() = when {
            effectivePingMs in 1..60 && speedBps >= 20_000_000 -> 4
            effectivePingMs in 1..120 && speedBps >= 5_000_000 -> 3
            effectivePingMs in 1..250 -> 2
            isCustomImported -> 4
            else -> 1
        }
}

data class IpInfo(
    val ip: String = "",
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val isp: String = "",
    val isChecking: Boolean = false,
    val error: String? = null,
    val checkedAtMs: Long = 0L
) {
    val hasIp: Boolean get() = ip.isNotBlank()
}

data class TrafficSample(
    val timestampMs: Long,
    val downloadMbps: Double,
    val uploadMbps: Double
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isBypassed: Boolean
)
