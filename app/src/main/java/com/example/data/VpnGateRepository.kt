package com.example.data

import android.content.Context
import android.util.Base64
import com.example.model.VpnProtocolType
import com.example.model.VpnServer
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class ServerDirectoryResult(
    val servers: List<VpnServer>,
    val fetchedAtMs: Long,
    val fromCache: Boolean,
    val errorMessage: String? = null
)

class VpnGateRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cacheFile = File(context.filesDir, "vpngate_live_cache.csv")

    suspend fun fetchLiveServers(forceRefresh: Boolean = true): ServerDirectoryResult =
        withContext(Dispatchers.IO) {
            if (!forceRefresh && cacheFile.exists()) {
                val parsed = parseCsv(cacheFile.readText())
                if (parsed.isNotEmpty()) {
                    return@withContext ServerDirectoryResult(
                        servers = parsed,
                        fetchedAtMs = cacheFile.lastModified(),
                        fromCache = true
                    )
                }
            }

            val urls = listOf(
                "https://www.vpngate.net/api/iphone/",
                "http://www.vpngate.net/api/iphone/"
            )

            var lastError: String? = null
            for (url in urls) {
                try {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "TurboShield-Android/1.0")
                        .build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            lastError = "Relay directory returned HTTP ${response.code}"
                            return@use
                        }
                        val body = response.body?.string().orEmpty()
                        val servers = parseCsv(body)
                        if (servers.isNotEmpty()) {
                            cacheFile.writeText(body)
                            return@withContext ServerDirectoryResult(
                                servers = servers,
                                fetchedAtMs = System.currentTimeMillis(),
                                fromCache = false
                            )
                        } else {
                            lastError = "Relay directory returned zero OpenVPN nodes"
                        }
                    }
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Unable to reach relay directory"
                }
            }

            if (cacheFile.exists()) {
                val cached = parseCsv(cacheFile.readText())
                if (cached.isNotEmpty()) {
                    return@withContext ServerDirectoryResult(
                        servers = cached,
                        fetchedAtMs = cacheFile.lastModified(),
                        fromCache = true,
                        errorMessage = lastError
                    )
                }
            }

            ServerDirectoryResult(
                servers = emptyList(),
                fetchedAtMs = 0L,
                fromCache = false,
                errorMessage = lastError ?: "Failed to fetch live VPN relay list"
            )
        }

    suspend fun measureTcpLatencyMs(ip: String, port: Int, timeoutMs: Int = 1800): Int? =
        withContext(Dispatchers.IO) {
            if (ip.isBlank() || port <= 0) return@withContext null
            runCatching {
                val startNs = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), timeoutMs)
                }
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                elapsedMs
            }.getOrNull()
        }

    suspend fun measureLatencies(servers: List<VpnServer>): Map<String, Int?> = coroutineScope {
        servers.take(15).map { server ->
            async {
                server.id to measureTcpLatencyMs(server.ip, server.port)
            }
        }.awaitAll().toMap()
    }

    private fun parseCsv(rawCsv: String): List<VpnServer> {
        val lines = rawCsv.lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() && !it.startsWith("*") }
            .toList()
        if (lines.size < 2) return emptyList()

        val header = lines.first().removePrefix("#").split(",")
        val idxHost = header.indexOf("HostName")
        val idxIp = header.indexOf("IP")
        val idxScore = header.indexOf("Score")
        val idxPing = header.indexOf("Ping")
        val idxSpeed = header.indexOf("Speed")
        val idxCountryLong = header.indexOf("CountryLong")
        val idxCountryShort = header.indexOf("CountryShort")
        val idxSessions = header.indexOf("NumVpnSessions")
        val idxOperator = header.indexOf("Operator")
        val idxConfig = header.indexOf("OpenVPN_ConfigData_Base64")

        if (idxIp < 0 || idxConfig < 0) return emptyList()

        val result = mutableListOf<VpnServer>()
        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size <= idxConfig) continue

            val ip = cols[idxIp].trim()
            val b64 = cols[idxConfig].trim()
            if (ip.isEmpty() || b64.isEmpty()) continue

            val rawOvpn = runCatching {
                String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull() ?: continue

            if (!rawOvpn.contains("remote ") || !rawOvpn.contains("<ca>")) continue

            val (parsedPort, parsedProto) = extractRemotePortAndProto(rawOvpn)
            val countryLong = cols.getOrNull(idxCountryLong)?.trim().orEmpty().ifEmpty { "Global Relay" }
            val countryShort = cols.getOrNull(idxCountryShort)?.trim().orEmpty().ifEmpty { "UN" }
            val hostName = cols.getOrNull(idxHost)?.trim().orEmpty().ifEmpty { ip }
            val ping = cols.getOrNull(idxPing)?.trim()?.toIntOrNull() ?: 999
            val speed = cols.getOrNull(idxSpeed)?.trim()?.toLongOrNull() ?: 0L
            val score = cols.getOrNull(idxScore)?.trim()?.toLongOrNull() ?: 0L
            val sessions = cols.getOrNull(idxSessions)?.trim()?.toIntOrNull() ?: 0
            val operator = cols.getOrNull(idxOperator)?.trim().orEmpty().ifEmpty { "Public Relay" }

            result.add(
                VpnServer(
                    id = "vg_${ip}_$parsedPort",
                    hostName = hostName,
                    ip = ip,
                    port = parsedPort,
                    transport = parsedProto.uppercase(),
                    countryLong = countryLong,
                    countryShort = countryShort,
                    pingMs = if (ping <= 0) 999 else ping,
                    speedBps = speed,
                    numSessions = sessions,
                    score = score,
                    operatorName = operator,
                    rawConfig = rawOvpn,
                    protocolType = VpnProtocolType.OPENVPN,
                    isCustomImported = false
                )
            )
        }
        return result.sortedByDescending { it.score }
    }

    private fun extractRemotePortAndProto(ovpn: String): Pair<Int, String> {
        var port = 443
        var proto = "TCP"
        for (line in ovpn.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("proto ")) {
                val p = trimmed.removePrefix("proto ").trim()
                if (p.contains("udp", ignoreCase = true)) proto = "UDP"
                else if (p.contains("tcp", ignoreCase = true)) proto = "TCP"
            } else if (trimmed.startsWith("remote ")) {
                val parts = trimmed.split(Regex("\\s+"))
                if (parts.size >= 3) {
                    parts[2].toIntOrNull()?.let { port = it }
                }
            }
        }
        return port to proto
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = ArrayList<String>(16)
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }
}
