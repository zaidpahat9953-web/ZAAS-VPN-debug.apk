package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TrafficSample
import com.example.model.VpnConnectionStatus
import com.example.ui.VpnDashboardState
import com.example.ui.components.formatBytesHuman
import com.example.ui.components.formatDurationHms
import com.example.ui.components.formatSpeedMbps
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UploadPurple

@Composable
fun StatsScreen(
    state: VpnDashboardState,
    onRefreshIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Live Telemetry & IP",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
                color = TextPrimary
            )

            // Real IP Verification Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real Public IP Verification",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                            color = TextPrimary
                        )
                        Text(
                            text = if (state.engine.status == VpnConnectionStatus.CONNECTED) {
                                "Traffic routed through remote tunnel"
                            } else {
                                "Direct ISP connection (VPN off)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.engine.status == VpnConnectionStatus.CONNECTED) ConnectedEmerald else TextSecondary
                        )
                    }
                    Button(
                        onClick = onRefreshIp,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stats_verify_ip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check IP")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IpComparisonBox(
                        title = "Before VPN",
                        ip = state.baselineIpInfo.ip.ifBlank { "Checking…" },
                        location = listOfNotNull(
                            state.baselineIpInfo.city.takeIf { it.isNotBlank() },
                            state.baselineIpInfo.country.takeIf { it.isNotBlank() }
                        ).joinToString(", ").ifBlank { "—" },
                        isp = state.baselineIpInfo.isp.ifBlank { "—" },
                        accent = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IpComparisonBox(
                        title = "Current Active IP",
                        ip = if (state.currentIpInfo.isChecking) "Checking…" else state.currentIpInfo.ip.ifBlank { state.currentIpInfo.error ?: "Unavailable" },
                        location = listOfNotNull(
                            state.currentIpInfo.city.takeIf { it.isNotBlank() },
                            state.currentIpInfo.country.takeIf { it.isNotBlank() }
                        ).joinToString(", ").ifBlank { "—" },
                        isp = state.currentIpInfo.isp.ifBlank { "—" },
                        accent = if (state.engine.status == VpnConnectionStatus.CONNECTED) ConnectedEmerald else ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Throughput Chart
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Real-Time Tunnel Speed",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "↓ ${formatSpeedMbps(state.engine.downloadMbps)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = ElectricCyan
                        )
                        Text(
                            text = "↑ ${formatSpeedMbps(state.engine.uploadMbps)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = UploadPurple
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                ThroughputHistoryChart(
                    samples = state.engine.trafficHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }

            // Session & Lifetime Byte Counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCounterCard(
                    title = "Session Data",
                    primaryValue = formatBytesHuman(state.engine.sessionRxBytes + state.engine.sessionTxBytes),
                    subLine = "↓ ${formatBytesHuman(state.engine.sessionRxBytes)}  ↑ ${formatBytesHuman(state.engine.sessionTxBytes)}",
                    extra = "Duration: ${formatDurationHms(state.engine.elapsedSeconds)}",
                    modifier = Modifier.weight(1f)
                )
                StatCounterCard(
                    title = "Lifetime Tunnel",
                    primaryValue = formatBytesHuman(state.settings.lifetimeRxBytes + state.settings.lifetimeTxBytes),
                    subLine = "↓ ${formatBytesHuman(state.settings.lifetimeRxBytes)}  ↑ ${formatBytesHuman(state.settings.lifetimeTxBytes)}",
                    extra = "DNS: ${state.settings.dnsPreset.label}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Connection Event Logs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Tunnel Diagnostics Log",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (state.engine.logs.isEmpty()) {
                    Text(
                        text = "No connection events recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.engine.logs.takeLast(12).reversed().forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                ),
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun IpComparisonBox(
    title: String,
    ip: String,
    location: String,
    isp: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardElevated.copy(alpha = 0.7f))
            .border(1.dp, DividerNavy, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = ip,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = location,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = isp,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatCounterCard(
    title: String,
    primaryValue: String,
    subLine: String,
    extra: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassCardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subLine,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp),
            color = ElectricCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = extra,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ThroughputHistoryChart(
    samples: List<TrafficSample>,
    modifier: Modifier = Modifier
) {
    if (samples.size < 2) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(GlassCardElevated.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Connect to stream live Rx / Tx speed graph",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassCardElevated.copy(alpha = 0.45f))
            .padding(8.dp)
    ) {
        val maxVal = samples.maxOf { maxOf(it.downloadMbps, it.uploadMbps) }.coerceAtLeast(1.0)
        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)

        // Subtle horizontal grid lines
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(
                color = DividerNavy.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val dlPath = Path()
        val dlFill = Path()
        val ulPath = Path()

        samples.forEachIndexed { idx, s ->
            val x = idx * stepX
            val yDl = size.height - ((s.downloadMbps / maxVal).toFloat() * size.height * 0.9f) - size.height * 0.05f
            val yUl = size.height - ((s.uploadMbps / maxVal).toFloat() * size.height * 0.9f) - size.height * 0.05f
            if (idx == 0) {
                dlPath.moveTo(x, yDl)
                dlFill.moveTo(x, size.height)
                dlFill.lineTo(x, yDl)
                ulPath.moveTo(x, yUl)
            } else {
                dlPath.lineTo(x, yDl)
                dlFill.lineTo(x, yDl)
                ulPath.lineTo(x, yUl)
            }
        }
        dlFill.lineTo((samples.size - 1) * stepX, size.height)
        dlFill.close()

        drawPath(
            path = dlFill,
            brush = Brush.verticalGradient(listOf(ElectricCyan.copy(alpha = 0.32f), Color.Transparent))
        )
        drawPath(
            path = dlPath,
            color = ElectricCyan,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = ulPath,
            color = UploadPurple,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
