package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VpnConnectionStatus
import com.example.ui.VpnDashboardState
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.GlowingPowerButton
import com.example.ui.components.RocketVectorArt
import com.example.ui.components.SignalStrengthBars
import com.example.ui.components.SkylineSilhouetteCanvas
import com.example.ui.components.TurboShieldLogoBadge
import com.example.ui.components.WorldDotMapCanvas
import com.example.ui.components.formatDurationHms
import com.example.ui.components.formatSpeedMbps
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.DividerNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassCardBorderBright
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.GlowCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UploadPurple

@Composable
fun HomeScreen(
    state: VpnDashboardState,
    onPowerClick: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenTools: () -> Unit,
    onImportProfile: () -> Unit,
    onRefreshIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = state.engine.status
    val isConnected = status == VpnConnectionStatus.CONNECTED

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
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TurboShieldLogoBadge()
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                                    append("ZAAS ")
                                }
                                withStyle(SpanStyle(color = ElectricCyan, fontWeight = FontWeight.Bold)) {
                                    append("VPN")
                                }
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 23.sp
                            )
                        )
                        Text(
                            text = "Secure. Private. Unlimited.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(GlassCardElevated.copy(alpha = 0.78f))
                            .border(1.dp, GlassCardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onImportProfile,
                            modifier = Modifier.testTag("home_import_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Import VPN Profile",
                                tint = GlowCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(GlassCardElevated.copy(alpha = 0.78f))
                            .border(1.dp, GlassCardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onOpenTools,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "VPN Settings & Split Tunneling",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // World Map + Central Power Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
                contentAlignment = Alignment.Center
            ) {
                WorldDotMapCanvas(
                    isConnected = isConnected,
                    countryCode = state.selectedServer?.countryShort,
                    modifier = Modifier.fillMaxSize()
                )
                GlowingPowerButton(
                    status = status,
                    onClick = onPowerClick
                )
            }

            // Status + Live Public IP Pill
            val pillBorderColor = when (status) {
                VpnConnectionStatus.CONNECTED -> ElectricCyan.copy(alpha = 0.75f)
                VpnConnectionStatus.CONNECTING, VpnConnectionStatus.DISCONNECTING -> ConnectingAmber.copy(alpha = 0.7f)
                VpnConnectionStatus.ERROR -> ErrorCoral.copy(alpha = 0.7f)
                VpnConnectionStatus.DISCONNECTED -> GlassCardBorderBright
            }
            val dotColor = when (status) {
                VpnConnectionStatus.CONNECTED -> ConnectedEmerald
                VpnConnectionStatus.CONNECTING, VpnConnectionStatus.DISCONNECTING -> ConnectingAmber
                VpnConnectionStatus.ERROR -> ErrorCoral
                VpnConnectionStatus.DISCONNECTED -> TextSecondary
            }
            val headlineStatus = when (status) {
                VpnConnectionStatus.CONNECTED -> "Your internet is now secure!"
                VpnConnectionStatus.CONNECTING -> "Establishing encrypted tunnel…"
                VpnConnectionStatus.DISCONNECTING -> "Disconnecting VPN tunnel…"
                VpnConnectionStatus.ERROR -> state.engine.lastError ?: "Connection failed — tap retry"
                VpnConnectionStatus.DISCONNECTED -> "Your connection is unprotected"
            }
            val ipSubline = when {
                state.currentIpInfo.isChecking -> "Verifying live public IP…"
                state.currentIpInfo.hasIp -> {
                    val loc = listOfNotNull(
                        state.currentIpInfo.city.takeIf { it.isNotBlank() },
                        state.currentIpInfo.country.takeIf { it.isNotBlank() }
                    ).joinToString(", ")
                    if (loc.isNotBlank()) "Public IP: ${state.currentIpInfo.ip} • $loc"
                    else "Public IP: ${state.currentIpInfo.ip}"
                }
                state.currentIpInfo.error != null -> "IP Check: ${state.currentIpInfo.error}"
                else -> "Tap to verify live public IP"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(GlassCardBg, GlassCardElevated, GlassCardBg)
                        )
                    )
                    .border(1.2.dp, pillBorderColor, RoundedCornerShape(30.dp))
                    .testTag("ip_status_pill")
                    .clickable(role = Role.Button, onClick = onRefreshIp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headlineStatus,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ipSubline,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh Public IP",
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Column Live Telemetry Card (Real TrafficStats + Timer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg.copy(alpha = 0.92f))
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryMetricColumn(
                    label = "Download",
                    value = formatSpeedMbps(state.engine.downloadMbps),
                    accentColor = ElectricCyan,
                    iconType = TelemetryIconType.DOWNLOAD,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.7f)
                        .background(DividerNavy)
                )
                TelemetryMetricColumn(
                    label = "Upload",
                    value = formatSpeedMbps(state.engine.uploadMbps),
                    accentColor = UploadPurple,
                    iconType = TelemetryIconType.UPLOAD,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.7f)
                        .background(DividerNavy)
                )
                TelemetryMetricColumn(
                    label = "Connected Time",
                    value = formatDurationHms(state.engine.elapsedSeconds),
                    accentColor = ConnectedEmerald,
                    iconType = TelemetryIconType.CLOCK,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Server Card (Matches sample layout with Flag, Country/Host, Skyline, Signal Bars)
            val server = state.selectedServer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(GlassCardBg, GlassCardElevated)
                        )
                    )
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(22.dp))
                    .testTag("home_server_card")
                    .clickable(role = Role.Button, onClick = onOpenServers)
            ) {
                SkylineSilhouetteCanvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .width(150.dp)
                        .height(78.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountryFlagBadge(
                        countryCode = server?.countryShort ?: "UN",
                        size = 48.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isConnected) "Connected to" else "Selected Server",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = server?.countryLong
                                    ?: if (state.isLoadingServers) "Loading live relays…" else "Tap to choose server",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFamily
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Switch server",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (server != null) {
                            val pingText = if (server.effectivePingMs in 1..900) "${server.effectivePingMs} ms" else "Live"
                            Text(
                                text = "${server.ip} • ${server.protocolType.label} ${server.transport} • $pingText",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp
                                ),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SignalStrengthBars(bars = server?.signalBars ?: 0)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Action Card (Custom .ovpn / WireGuard .conf import, styled after bottom banner)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF10224A), Color(0xFF16326A), Color(0xFF0E1D3E))
                        )
                    )
                    .border(1.dp, GlassCardBorderBright.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RocketVectorArt()
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Config & DNS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "Import .ovpn or WireGuard .conf, or use ${state.settings.dnsPreset.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onImportProfile,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("home_import_cta_button")
                ) {
                    Text(
                        text = "Import",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private enum class TelemetryIconType { DOWNLOAD, UPLOAD, CLOCK }

@Composable
private fun TelemetryMetricColumn(
    label: String,
    value: String,
    accentColor: Color,
    iconType: TelemetryIconType,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val stroke = 2.2.dp.toPx()
            val w = size.width
            val h = size.height
            when (iconType) {
                TelemetryIconType.DOWNLOAD -> {
                    drawLine(accentColor, Offset(w * 0.5f, h * 0.15f), Offset(w * 0.5f, h * 0.72f), stroke, StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(w * 0.25f, h * 0.50f)
                        lineTo(w * 0.50f, h * 0.76f)
                        lineTo(w * 0.75f, h * 0.50f)
                    }
                    drawPath(p, accentColor, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(accentColor, Offset(w * 0.20f, h * 0.90f), Offset(w * 0.80f, h * 0.90f), stroke, StrokeCap.Round)
                }
                TelemetryIconType.UPLOAD -> {
                    drawLine(accentColor, Offset(w * 0.5f, h * 0.85f), Offset(w * 0.5f, h * 0.26f), stroke, StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(w * 0.25f, h * 0.48f)
                        lineTo(w * 0.50f, h * 0.22f)
                        lineTo(w * 0.75f, h * 0.48f)
                    }
                    drawPath(p, accentColor, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(accentColor, Offset(w * 0.20f, h * 0.12f), Offset(w * 0.80f, h * 0.12f), stroke, StrokeCap.Round)
                }
                TelemetryIconType.CLOCK -> {
                    val r = size.minDimension * 0.42f
                    val c = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(accentColor, radius = r, style = Stroke(stroke))
                    drawLine(accentColor, c, Offset(c.x, c.y - r * 0.52f), stroke, StrokeCap.Round)
                    drawLine(accentColor, c, Offset(c.x + r * 0.44f, c.y + r * 0.22f), stroke, StrokeCap.Round)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = TextPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}
