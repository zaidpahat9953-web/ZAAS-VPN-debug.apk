package com.example.data

import com.example.model.IpInfo
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class IpCheckRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchPublicIpInfo(): IpInfo = withContext(Dispatchers.IO) {
        // Primary: ipwho.is (HTTPS, returns IP, country, city, ISP/org)
        runCatching {
            val req = Request.Builder()
                .url("https://ipwho.is/")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (json.optBoolean("success", true)) {
                        val ip = json.optString("ip")
                        if (ip.isNotBlank()) {
                            val connection = json.optJSONObject("connection")
                            val isp = connection?.optString("isp").orEmpty()
                                .ifBlank { connection?.optString("org").orEmpty() }
                            return@withContext IpInfo(
                                ip = ip,
                                country = json.optString("country"),
                                countryCode = json.optString("country_code"),
                                city = json.optString("city"),
                                isp = isp,
                                isChecking = false,
                                checkedAtMs = System.currentTimeMillis()
                            )
                        }
                    }
                }
            }
        }

        // Secondary: api.ipify.org + country fallback via ipapi.co
        runCatching {
            val req = Request.Builder()
                .url("https://ipapi.co/json/")
                .header("User-Agent", "TurboShield/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val ip = json.optString("ip")
                    if (ip.isNotBlank()) {
                        return@withContext IpInfo(
                            ip = ip,
                            country = json.optString("country_name"),
                            countryCode = json.optString("country_code"),
                            city = json.optString("city"),
                            isp = json.optString("org"),
                            isChecking = false,
                            checkedAtMs = System.currentTimeMillis()
                        )
                    }
                }
            }
        }

        // Tertiary: api.ipify.org (raw IP)
        return@withContext runCatching {
            val req = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val ip = json.optString("ip")
                    if (ip.isNotBlank()) {
                        return@runCatching IpInfo(
                            ip = ip,
                            isChecking = false,
                            checkedAtMs = System.currentTimeMillis()
                        )
                    }
                }
                IpInfo(
                    isChecking = false,
                    error = "HTTP ${resp.code} while checking IP"
                )
            }
        }.getOrElse { err ->
            IpInfo(
                isChecking = false,
                error = err.localizedMessage ?: "Unable to verify public IP"
            )
        }
    }
}
