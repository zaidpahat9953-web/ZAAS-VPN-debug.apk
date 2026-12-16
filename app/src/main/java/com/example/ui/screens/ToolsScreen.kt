package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DnsPreset
import com.example.ui.VpnDashboardState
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

@Composable
fun ToolsScreen(
    state: VpnDashboardState,
    onSelectDns: (DnsPreset) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleBypassLan: (Boolean) -> Unit,
    onLoadApps: () -> Unit,
    onToggleBypassApp: (String) -> Unit,
    onImportProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    var appFilter by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (state.installedApps.isEmpty() && !state.isLoadingApps) {
            onLoadApps()
        }
    }

    val filteredApps = remember(state.installedApps, appFilter) {
        if (appFilter.isBlank()) state.installedApps
        else state.installedApps.filter {
            it.appName.contains(appFilter, ignoreCase = true) ||
                it.packageName.contains(appFilter, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Text(
                    text = "VPN Tools & Routing",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                Text(
                    text = "Custom profiles, DNS resolvers, and per-app split tunneling",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Import Custom Profile Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardElevated)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import .ovpn or WireGuard .conf",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                        color = TextPrimary
                    )
                    Text(
                        text = "Connect to your own OpenVPN or WireGuard VPS, WARP, or private gateway.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onImportProfile,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tools_import_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import")
                }
            }
        }

        // DNS Resolver Presets
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Encrypted Tunnel DNS",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                DnsPreset.entries.forEach { preset ->
                    val selected = state.settings.dnsPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) ElectricBlue.copy(alpha = 0.2f) else GlassCardElevated.copy(alpha = 0.5f))
                            .border(
                                1.dp,
                                if (selected) ElectricCyan else DividerNavy,
                                RoundedCornerShape(14.dp)
                            )
                            .testTag("dns_option_${preset.id}")
                            .clickable(role = Role.RadioButton) { onSelectDns(preset) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected DNS",
                                tint = ConnectedEmerald
                            )
                        }
                    }
                }
            }
        }

        // Connection Switches
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tunnel Behavior",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                SettingToggleRow(
                    title = "Auto-Reconnect on Drop",
                    subtitle = "Automatically restore tunnel if mobile/Wi-Fi network switches",
                    checked = state.settings.autoReconnect,
                    onCheckedChange = onToggleAutoReconnect
                )
                SettingToggleRow(
                    title = "Bypass Local LAN",
                    subtitle = "Keep local printers, Chromecast, and router admin reachable",
                    checked = state.settings.bypassLan,
                    onCheckedChange = onToggleBypassLan
                )
            }
        }

        // Split Tunneling Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Split Tunneling (Bypass VPN)",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                Text(
                    text = "Toggle apps that should connect directly without VPN (${state.settings.bypassedPackages.size} bypassed). Reconnect to apply changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    placeholder = { Text("Filter installed apps (e.g. Telegram, Chrome)…", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlassCardElevated.copy(alpha = 0.5f),
                        unfocusedContainerColor = GlassCardElevated.copy(alpha = 0.5f),
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = DividerNavy,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.isLoadingApps) {
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(
                        color = ElectricCyan,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        items(filteredApps, key = { it.packageName }) { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Switch) { onToggleBypassApp(app.packageName) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = app.isBypassed,
                    onCheckedChange = { onToggleBypassApp(app.packageName) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ElectricBlue,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = GlassCardElevated
                    )
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassCardBg)
                    .border(1.dp, GlassCardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "About ZAAS VPN",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary
                )
                Text(
                    text = "Developer: zaid.1.a",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = ElectricCyan
                )
                Text(
                    text = "OpenVPN 3 & WireGuard encrypted tunnel engine",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = GlassCardElevated
            )
        )
    }
}
