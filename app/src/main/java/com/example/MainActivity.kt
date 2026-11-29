package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BottomNavBar
import com.example.ui.components.NavScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.theme.LastDropTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LastDropTheme {
                SubscriptionTrackerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SubscriptionTrackerApp(viewModel: MainViewModel) {
    var currentScreen by remember { mutableStateOf(NavScreen.DASHBOARD) }

    val providersWithPlans by viewModel.providerHierarchy.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Crossfade(
            targetState = currentScreen,
            modifier = Modifier.fillMaxSize(),
            label = "screen_crossfade"
        ) { screen ->
            when (screen) {
                NavScreen.DASHBOARD -> DashboardScreen(
                    providersWithPlans = providersWithPlans,
                    onToggleMarkedUsed = { q, isUsed -> viewModel.toggleQuotaMarkedUsed(q.id, isUsed) },
                    onUpdateQuota = { q -> viewModel.updateQuota(q) }
                )

                NavScreen.SUBSCRIPTIONS -> SubscriptionsScreen(
                    providersWithPlans = providersWithPlans,
                    onUpdateServiceVisibility = { id, vis -> viewModel.updateServiceVisibility(id, vis) },
                    onUpdateQuota = { quota -> viewModel.updateQuota(quota) }
                )
            }
        }

        // Floating Bottom Navigation Pill overlay
        BottomNavBar(
            currentScreen = currentScreen,
            onNavigate = { screen -> currentScreen = screen },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

