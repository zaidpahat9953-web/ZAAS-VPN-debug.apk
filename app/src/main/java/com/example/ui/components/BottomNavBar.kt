package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.NavBarBg
import com.example.ui.theme.TextSecondary

enum class VpnTab(val route: String, val label: String) {
    HOME("home", "Home"),
    SERVERS("servers", "Servers"),
    STATS("stats", "Stats"),
    TOOLS("tools", "Tools")
}

@Composable
fun TurboBottomNavBar(
    currentTab: VpnTab,
    onSelectTab: (VpnTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(NavBarBg.copy(alpha = 0.96f))
            .border(width = 0.8.dp, color = GlassCardBorder.copy(alpha = 0.7f))
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VpnTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("nav_tab_${tab.route}")
                        .clickable(role = Role.Tab) { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TabIcon(tab = tab, selected = selected)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ElectricCyan else TextSecondary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (selected) 26.dp else 0.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) ElectricCyan else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
fun TurboNavigationRail(
    currentTab: VpnTab,
    onSelectTab: (VpnTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = NavBarBg,
        contentColor = TextSecondary
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        TurboShieldLogoBadge()
        Spacer(modifier = Modifier.height(24.dp))
        VpnTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { TabIcon(tab = tab, selected = selected) },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricCyan,
                    selectedTextColor = ElectricCyan,
                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun TabIcon(tab: VpnTab, selected: Boolean) {
    val tint = if (selected) ElectricCyan else TextSecondary
    when (tab) {
        VpnTab.HOME -> Icon(
            imageVector = if (selected) Icons.Filled.Home else Icons.Outlined.Home,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        VpnTab.SERVERS -> Canvas(modifier = Modifier.size(22.dp)) {
            val r = size.minDimension * 0.42f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = tint, radius = r, style = Stroke(width = 1.8.dp.toPx()))
            drawOval(
                color = tint,
                topLeft = Offset(c.x - r * 0.48f, c.y - r),
                size = Size(r * 0.96f, r * 2f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawLine(
                color = tint,
                start = Offset(c.x - r, c.y),
                end = Offset(c.x + r, c.y),
                strokeWidth = 1.4.dp.toPx()
            )
        }
        VpnTab.STATS -> Canvas(modifier = Modifier.size(22.dp)) {
            val barW = size.width * 0.18f
            val gap = size.width * 0.12f
            val startX = size.width * 0.14f
            val heights = listOf(0.38f, 0.72f, 0.54f)
            heights.forEachIndexed { idx, frac ->
                val bh = size.height * frac
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(startX + idx * (barW + gap), size.height * 0.88f - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
        VpnTab.TOOLS -> Icon(
            imageVector = if (selected) Icons.Filled.Settings else Icons.Outlined.Settings,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
