package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SurfaceContainer

enum class NavScreen(val route: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    SUBSCRIPTIONS("subscriptions", "Subscriptions")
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .shadow(elevation = 18.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(SurfaceContainer.copy(alpha = 0.96f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                screen = NavScreen.DASHBOARD,
                isSelected = currentScreen == NavScreen.DASHBOARD,
                activeIcon = Icons.Filled.Dashboard,
                inactiveIcon = Icons.Outlined.Dashboard,
                testTag = "nav_dashboard",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(NavScreen.DASHBOARD) }
            )
            NavItem(
                screen = NavScreen.SUBSCRIPTIONS,
                isSelected = currentScreen == NavScreen.SUBSCRIPTIONS,
                activeIcon = Icons.Filled.FolderCopy,
                inactiveIcon = Icons.Outlined.FolderCopy,
                testTag = "nav_subscriptions",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(NavScreen.SUBSCRIPTIONS) }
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        label = "navContentColor"
    )

    val backgroundAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isSelected) 0.16f else 0.0f,
        label = "bgAlpha"
    )

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = backgroundAlpha))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) activeIcon else inactiveIcon,
            contentDescription = screen.title,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = screen.title,
            color = contentColor,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
