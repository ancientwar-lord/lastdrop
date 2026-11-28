package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.SurfaceContainer

enum class NavScreen(val route: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    SUBSCRIPTIONS("subscriptions", "Subscriptions"),
    SERVICES("services", "Services"),
    HISTORY("history", "History & Analytics")
}

@Composable
fun BottomNavBar(
    currentScreen: NavScreen,
    onNavigate: (NavScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(CircleShape)
                .background(SurfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                screen = NavScreen.DASHBOARD,
                isSelected = currentScreen == NavScreen.DASHBOARD,
                activeIcon = Icons.Filled.Dashboard,
                inactiveIcon = Icons.Outlined.Dashboard,
                testTag = "nav_dashboard",
                onClick = { onNavigate(NavScreen.DASHBOARD) }
            )
            NavItem(
                screen = NavScreen.SUBSCRIPTIONS,
                isSelected = currentScreen == NavScreen.SUBSCRIPTIONS,
                activeIcon = Icons.Filled.FolderCopy,
                inactiveIcon = Icons.Outlined.FolderCopy,
                testTag = "nav_subscriptions",
                onClick = { onNavigate(NavScreen.SUBSCRIPTIONS) }
            )
            NavItem(
                screen = NavScreen.SERVICES,
                isSelected = currentScreen == NavScreen.SERVICES,
                activeIcon = Icons.Filled.Tune,
                inactiveIcon = Icons.Outlined.Tune,
                testTag = "nav_services",
                onClick = { onNavigate(NavScreen.SERVICES) }
            )
            NavItem(
                screen = NavScreen.HISTORY,
                isSelected = currentScreen == NavScreen.HISTORY,
                activeIcon = Icons.Filled.Analytics,
                inactiveIcon = Icons.Outlined.Analytics,
                testTag = "nav_history",
                onClick = { onNavigate(NavScreen.HISTORY) }
            )
        }
    }
}

@Composable
private fun NavItem(
    screen: NavScreen,
    isSelected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        label = "iconTint"
    )

    val backgroundAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isSelected) 0.15f else 0.0f,
        label = "bgAlpha"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = backgroundAlpha))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSelected) activeIcon else inactiveIcon,
            contentDescription = screen.title,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}
