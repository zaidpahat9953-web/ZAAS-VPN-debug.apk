package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ServerSortOption
import com.example.model.VpnServer
import com.example.ui.VpnDashboardState
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.SignalStrengthBars
import com.example.ui.components.countryCodeToFlagEmoji
import com.example.ui.components.formatElapsedAgo
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassCardBorderBright
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UploadPurple
import java.util.Locale

@Composable
fun ServersScreen(
    state: VpnDashboardState,
    onSearchChange: (String) -> Unit,
    onSelectCountry: (String?) -> Unit,
    onSelectSort: (ServerSortOption) -> Unit,
    onRefreshServers: () -> Unit,
    onPingTopServers: () -> Unit,
    onPingSingleServer: (VpnServer) -> Unit,
    onSelectAndConnect: (VpnServer) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onImportProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Relay Servers",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
                        color = TextPrimary
                    )
                    val metaText = buildString {
                        append("${state.allServers.size} active nodes")
                        if (state.serversUpdatedAtMs > 0L) {
                            append(" • ${if (state.serversFromCache) "Cached" else "Live"} ${formatElapsedAgo(state.serversUpdatedAtMs)}")
                        }
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onImportProfile,
                        modifier = Modifier.testTag("servers_import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Import .ovpn or .conf file",
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = onRefreshServers,
                        modifier = Modifier.testTag("servers_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh live server directory",
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search country, IP, or relay host…", color = TextSecondary) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassCardBg,
                    unfocusedContainerColor = GlassCardBg,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("servers_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Country Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.selectedCountryCode == null,
                        onClick = { onSelectCountry(null) },
                        label = { Text("All (${state.allServers.size})") },
                        colors = turboChipColors()
                    )
                }
                if (state.allServers.any { it.isCustomImported }) {
                    item {
                        FilterChip(
                            selected = state.selectedCountryCode == "CUSTOM",
                            onClick = { onSelectCountry("CUSTOM") },
                            label = { Text("Imported") },
                            colors = turboChipColors()
                        )
                    }
                }
                items(state.availableCountries) { (code, name) ->
                    val flag = countryCodeToFlagEmoji(code) ?: ""
                    FilterChip(
                        selected = state.selectedCountryCode == code,
                        onClick = {
                            onSelectCountry(if (state.selectedCountryCode == code) null else code)
                        },
                        label = { Text("$flag $name".trim()) },
                        colors = turboChipColors()
                    )
                }
            }

            // Sort + Ping Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ServerSortOption.entries.forEach { option ->
                        val active = state.sortOption == option
                        FilterChip(
                            selected = active,
                            onClick = { onSelectSort(option) },
                            label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                            colors = turboChipColors()
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPingTopServers,
                    enabled = !state.isPingingServers && state.allServers.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (state.isPingingServers) "Pinging…" else "Test Ping",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }

            if (state.serversError != null && state.filteredServers.isNotEmpty()) {
                Text(
                    text = "Notice: ${state.serversError} (showing last live fetch)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            // List Content
            when {
                state.isLoadingServers && state.filteredServers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ElectricCyan)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Fetching live VPN Gate relays…", color = TextSecondary)
                        }
                    }
                }
                state.filteredServers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.serversError ?: "No matching VPN servers found",
                                style = MaterialTheme.typography.titleMedium,
                                color = ErrorCoral
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRefreshServers,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                ) {
                                    Text("Retry Live Fetch")
                                }
                                OutlinedButton(onClick = onImportProfile) {
                                    Text("Import .ovpn / .conf", color = ElectricCyan)
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.filteredServers, key = { it.id }) { server ->
                            val isSelected = server.id == state.selectedServer?.id
                            ServerRowCard(
                                server = server,
                                isSelected = isSelected,
                                onPingClick = { onPingSingleServer(server) },
                                onSelectClick = { onSelectAndConnect(server) },
                                onDeleteClick = if (server.isCustomImported) {
                                    { onDeleteCustom(server.id) }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerRowCard(
    server: VpnServer,
    isSelected: Boolean,
    onPingClick: () -> Unit,
    onSelectClick: () -> Unit,
    onDeleteClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) GlassCardElevated else GlassCardBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) ElectricCyan else GlassCardBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("server_item_${server.id}")
            .clickable(role = Role.Button, onClick = onSelectClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CountryFlagBadge(countryCode = server.countryShort, size = 44.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = server.countryLong,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (server.isCustomImported) UploadPurple.copy(alpha = 0.22f)
                            else ElectricCyan.copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${server.protocolType.label} ${server.transport}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (server.isCustomImported) UploadPurple else ElectricCyan
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val speedText = if (server.speedBps > 0L) {
                String.format(Locale.US, "%.1f Mbps", server.displaySpeedMbps)
            } else {
                "Custom"
            }
            val pingText = if (server.effectivePingMs in 1..900) "${server.effectivePingMs} ms" else "—"
            val sessionText = if (!server.isCustomImported) " • ${server.numSessions} users" else ""
            Text(
                text = "${server.ip}:${server.port} • $speedText • $pingText$sessionText",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp
                ),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onDeleteClick != null) {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete custom profile",
                    tint = ErrorCoral,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onPingClick)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                SignalStrengthBars(bars = server.signalBars)
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = ConnectedEmerald,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun turboChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = GlassCardBg,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
    selectedLabelColor = ElectricCyan
)
