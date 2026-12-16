package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VpnConnectionStatus
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlowCyan
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WorldMapDot
import com.example.ui.theme.WorldMapDotActive
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TurboShieldLogoBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(40.dp)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.22f)
            cubicTo(w * 0.88f, h * 0.58f, w * 0.72f, h * 0.82f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.28f, h * 0.82f, w * 0.12f, h * 0.58f, w * 0.12f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.linearGradient(
                colors = listOf(GlowCyan, ElectricBlue),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawPath(
            path = shield,
            color = Color.White.copy(alpha = 0.4f),
            style = Stroke(width = 2.dp.toPx())
        )
        // White padlock inside shield
        val lockBodyW = w * 0.34f
        val lockBodyH = h * 0.25f
        val lockLeft = (w - lockBodyW) / 2f
        val lockTop = h * 0.46f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(lockLeft, lockTop),
            size = Size(lockBodyW, lockBodyH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.38f, h * 0.30f),
            size = Size(w * 0.24f, h * 0.26f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun WorldDotMapCanvas(
    isConnected: Boolean,
    countryCode: String?,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mapPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Canvas(modifier = modifier) {
        val cols = 38
        val rows = 16
        val cellW = size.width / cols
        val cellH = size.height / rows
        val dotRadius = (minOf(cellW, cellH) * 0.24f).coerceAtLeast(1.8f)

        // Approximate continent dot-matrix bitmask (16 rows x 38 cols)
        val continentBands = listOf(
            3..9 to 1..4,    // North America West/North
            5..10 to 3..6,   // North America East
            9..12 to 8..13,  // South America
            16..21 to 2..5,  // Europe
            17..22 to 6..12, // Africa
            22..32 to 2..7,  // Asia
            27..31 to 7..9,  // SE Asia
            29..34 to 10..13 // Australia
        )

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val inLand = continentBands.any { (cRange, rRange) ->
                    c in cRange && r in rRange && ((r * 7 + c * 13) % 11 != 0)
                }
                if (inLand) {
                    val cx = (c + 0.5f) * cellW
                    val cy = (r + 0.5f) * cellH
                    val dotColor = if (isConnected) {
                        WorldMapDotActive.copy(alpha = 0.38f)
                    } else {
                        WorldMapDot.copy(alpha = 0.45f)
                    }
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
                }
            }
        }

        // Subtle orbital glow arcs behind the power button
        val center = Offset(size.width / 2f, size.height * 0.54f)
        drawOval(
            color = ElectricCyan.copy(alpha = if (isConnected) 0.24f else 0.12f),
            topLeft = Offset(center.x - size.width * 0.42f, center.y - size.height * 0.22f),
            size = Size(size.width * 0.84f, size.height * 0.44f),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawOval(
            color = GlowCyan.copy(alpha = if (isConnected) 0.16f else 0.08f),
            topLeft = Offset(center.x - size.width * 0.34f, center.y - size.height * 0.16f),
            size = Size(size.width * 0.68f, size.height * 0.32f),
            style = Stroke(width = 1.dp.toPx())
        )

        // Highlight beacon for target region
        val beaconOffset = regionOffsetForCountry(countryCode, size)
        drawCircle(
            color = (if (isConnected) ConnectedEmerald else ElectricCyan).copy(alpha = 0.35f * pulse),
            radius = 12.dp.toPx(),
            center = beaconOffset
        )
        drawCircle(
            color = if (isConnected) ConnectedEmerald else ElectricCyan,
            radius = 4.dp.toPx(),
            center = beaconOffset
        )
    }
}

private fun regionOffsetForCountry(code: String?, size: Size): Offset {
    val upper = code?.uppercase(Locale.US) ?: ""
    val (rx, ry) = when (upper) {
        "US", "CA", "MX" -> 0.22f to 0.34f
        "BR", "AR", "CL", "CO" -> 0.30f to 0.68f
        "GB", "DE", "FR", "NL", "CH", "SE", "PL", "IT", "ES" -> 0.50f to 0.28f
        "ZA", "EG", "NG", "KE" -> 0.53f to 0.58f
        "IN", "AE", "PK" -> 0.66f to 0.44f
        "JP", "KR", "TW", "HK" -> 0.81f to 0.35f
        "SG", "TH", "VN", "ID", "MY" -> 0.77f to 0.52f
        "AU", "NZ" -> 0.84f to 0.74f
        else -> 0.50f to 0.38f
    }
    return Offset(size.width * rx, size.height * ry)
}

@Composable
fun GlowingPowerButton(
    status: VpnConnectionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "powerGlow")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val ringColor = when (status) {
        VpnConnectionStatus.CONNECTED -> GlowCyan
        VpnConnectionStatus.CONNECTING, VpnConnectionStatus.DISCONNECTING -> ConnectingAmber
        VpnConnectionStatus.ERROR -> ErrorCoral
        VpnConnectionStatus.DISCONNECTED -> ElectricBlue
    }
    val statusLabel = when (status) {
        VpnConnectionStatus.CONNECTED -> "Connected"
        VpnConnectionStatus.CONNECTING -> "Connecting…"
        VpnConnectionStatus.DISCONNECTING -> "Stopping…"
        VpnConnectionStatus.ERROR -> "Retry"
        VpnConnectionStatus.DISCONNECTED -> "Tap to Connect"
    }

    Box(
        modifier = modifier
            .size(204.dp)
            .semantics {
                contentDescription = "VPN Power Toggle: $statusLabel"
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer aura & animated arc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.44f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (status == VpnConnectionStatus.CONNECTED) 0.45f else 0.25f),
                        ringColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f * (if (status == VpnConnectionStatus.DISCONNECTED) 1f else pulse)
                ),
                radius = size.minDimension * 0.50f
            )

            // Main crisp glowing ring
            drawCircle(
                color = ringColor.copy(alpha = 0.9f),
                radius = radius,
                style = Stroke(width = 3.5.dp.toPx())
            )

            // Inner subtle bevel ring
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = radius - 6.dp.toPx(),
                style = Stroke(width = 1.2.dp.toPx())
            )

            if (status == VpnConnectionStatus.CONNECTING || status == VpnConnectionStatus.DISCONNECTING) {
                drawArc(
                    color = ConnectingAmber,
                    startAngle = spinAngle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Clickable core circle
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = if (status == VpnConnectionStatus.CONNECTED) 0.85f else 0.42f),
                            Color(0xFF0A1B42),
                            Color(0xFF061028)
                        )
                    )
                )
                .testTag("vpn_power_button")
                .clickable(
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Crisp vector Power symbol
                Canvas(modifier = Modifier.size(44.dp)) {
                    val strokeW = 4.2.dp.toPx()
                    val r = size.minDimension * 0.36f
                    val c = Offset(size.width / 2f, size.height * 0.54f)
                    drawArc(
                        color = Color.White,
                        startAngle = -52f,
                        sweepAngle = 284f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(c.x, size.height * 0.10f),
                        end = Offset(c.x, c.y - r * 0.1f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            when (status) {
                                VpnConnectionStatus.CONNECTED -> ConnectedEmerald
                                VpnConnectionStatus.CONNECTING -> ConnectingAmber
                                VpnConnectionStatus.ERROR -> ErrorCoral
                                else -> TextSecondary.copy(alpha = 0.35f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (status == VpnConnectionStatus.CONNECTED) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            val p = Path().apply {
                                moveTo(size.width * 0.15f, size.height * 0.55f)
                                lineTo(size.width * 0.42f, size.height * 0.80f)
                                lineTo(size.width * 0.88f, size.height * 0.22f)
                            }
                            drawPath(
                                p,
                                color = Color(0xFF031910),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        }

        // Top-right floating shield badge (matching sample screenshot)
        if (status == VpnConnectionStatus.CONNECTED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-18).dp, y = 14.dp)
                    .size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        lineTo(w * 0.88f, h * 0.24f)
                        cubicTo(w * 0.88f, h * 0.58f, w * 0.72f, h * 0.82f, w * 0.5f, h * 0.94f)
                        cubicTo(w * 0.28f, h * 0.82f, w * 0.12f, h * 0.58f, w * 0.12f, h * 0.24f)
                        close()
                    }
                    drawPath(
                        path,
                        brush = Brush.linearGradient(listOf(Color(0xFF2BF0B5), Color(0xFF00B894)))
                    )
                    drawPath(path, color = Color(0xFFA7FFEB), style = Stroke(1.5.dp.toPx()))
                    val check = Path().apply {
                        moveTo(w * 0.34f, h * 0.52f)
                        lineTo(w * 0.46f, h * 0.64f)
                        lineTo(w * 0.68f, h * 0.38f)
                    }
                    drawPath(
                        check,
                        color = Color(0xFF04221B),
                        style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun CountryFlagBadge(
    countryCode: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val emoji = countryCodeToFlagEmoji(countryCode)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF19325E), Color(0xFF0F2040))
                )
            )
            .border(1.2.dp, GlassCardBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (emoji != null) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.52f).sp
            )
        } else {
            Text(
                text = countryCode.take(2).uppercase(Locale.US),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
            )
        }
    }
}

fun countryCodeToFlagEmoji(countryCode: String): String? {
    val code = countryCode.trim().uppercase(Locale.US)
    if (code.length != 2 || code == "UN" || code.any { it !in 'A'..'Z' }) return null
    val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

@Composable
fun SignalStrengthBars(
    bars: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..4) {
            val active = i <= bars
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((6 + i * 4).dp)
                    .clip(CircleShape)
                    .background(
                        if (active) ConnectedEmerald else TextSecondary.copy(alpha = 0.25f)
                    )
            )
        }
    }
}

@Composable
fun SkylineSilhouetteCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val color = Color(0xFF1F4C8F).copy(alpha = 0.42f)
        // Bridge towers & suspension cables (inspired by San Francisco silhouette in sample)
        val tower1X = w * 0.35f
        val tower2X = w * 0.78f
        val deckY = h * 0.72f
        drawRect(color = color, topLeft = Offset(tower1X - 3.dp.toPx(), h * 0.24f), size = Size(6.dp.toPx(), h * 0.76f))
        drawRect(color = color, topLeft = Offset(tower2X - 3.dp.toPx(), h * 0.16f), size = Size(6.dp.toPx(), h * 0.84f))
        drawLine(color = color, start = Offset(0f, deckY), end = Offset(w, deckY), strokeWidth = 3.dp.toPx())
        val cable1 = Path().apply {
            moveTo(0f, deckY)
            quadraticTo(tower1X * 0.5f, h * 0.65f, tower1X, h * 0.24f)
            quadraticTo((tower1X + tower2X) / 2f, deckY, tower2X, h * 0.16f)
            quadraticTo((tower2X + w) / 2f, h * 0.58f, w, deckY)
        }
        drawPath(cable1, color = color, style = Stroke(width = 1.6.dp.toPx()))
    }
}

@Composable
fun RocketVectorArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(56.dp)) {
        val w = size.width
        val h = size.height
        // Glow behind rocket
        drawCircle(
            brush = Brush.radialGradient(
                listOf(ElectricCyan.copy(alpha = 0.32f), Color.Transparent)
            ),
            radius = w * 0.52f
        )
        // Exhaust flame
        val flame = Path().apply {
            moveTo(w * 0.24f, h * 0.62f)
            lineTo(w * 0.08f, h * 0.88f)
            lineTo(w * 0.38f, h * 0.74f)
            close()
        }
        drawPath(flame, brush = Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF6D00))))
        // Rocket body
        val body = Path().apply {
            moveTo(w * 0.84f, h * 0.16f)
            quadraticTo(w * 0.56f, h * 0.20f, w * 0.28f, h * 0.54f)
            lineTo(w * 0.46f, h * 0.72f)
            quadraticTo(w * 0.80f, h * 0.44f, w * 0.84f, h * 0.16f)
            close()
        }
        drawPath(body, brush = Brush.linearGradient(listOf(Color(0xFFEFF6FF), Color(0xFF93C5FD))))
        // Rocket window
        drawCircle(
            color = ElectricBlue,
            radius = w * 0.09f,
            center = Offset(w * 0.57f, h * 0.43f)
        )
        drawCircle(
            color = GlowCyan,
            radius = w * 0.055f,
            center = Offset(w * 0.57f, h * 0.43f)
        )
    }
}

fun formatDurationHms(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

fun formatSpeedMbps(mbps: Double): String {
    return when {
        mbps >= 100.0 -> String.format(Locale.US, "%.0f Mbps", mbps)
        mbps >= 1.0 -> String.format(Locale.US, "%.1f Mbps", mbps)
        mbps >= 0.001 -> String.format(Locale.US, "%.0f Kbps", mbps * 1000.0)
        else -> "0.0 Mbps"
    }
}

fun formatBytesHuman(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun formatElapsedAgo(epochMs: Long): String {
    if (epochMs <= 0L) return "Not fetched"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        else -> "${diffSec / 3600L}h ago"
    }
}
