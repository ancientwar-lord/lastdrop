package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.templates.TemplatePlan
import com.example.data.templates.TemplateProvider
import com.example.ui.components.BottomNavBar
import com.example.ui.components.NavScreen
import com.example.ui.dialogs.AddSubscriptionWizardDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ServicesSearchScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UsageHistoryScreen
import com.example.ui.theme.FocusFlowTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FocusFlowTheme {
                SubscriptionTrackerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SubscriptionTrackerApp(viewModel: MainViewModel) {
    var currentScreen by remember { mutableStateOf(NavScreen.DASHBOARD) }
    var isAddSubscriptionWizardOpen by remember { mutableStateOf(false) }

    val providersWithPlans by viewModel.providerHierarchy.collectAsStateWithLifecycle()
    val dashboardFilter by viewModel.dashboardFilter.collectAsStateWithLifecycle()
    val cyclesHistory by viewModel.cyclesHistory.collectAsStateWithLifecycle()
    val creditTransactions by viewModel.creditTransactions.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            BottomNavBar(
                currentScreen = currentScreen,
                onNavigate = { screen -> currentScreen = screen }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = currentScreen,
                label = "screen_crossfade"
            ) { screen ->
                when (screen) {
                    NavScreen.DASHBOARD -> DashboardScreen(
                        providersWithPlans = providersWithPlans,
                        currentFilter = dashboardFilter,
                        onSelectFilter = { viewModel.setDashboardFilter(it) },
                        onUpdateServiceVisibility = { id, vis -> viewModel.updateServiceVisibility(id, vis) },
                        onUpdateServiceTracking = { id, tr -> viewModel.updateServiceTracking(id, tr) },
                        onConfirmQuotaFinished = { q, s, n -> viewModel.confirmQuotaFinished(q, s, n) },
                        onContinueTracking = { q -> viewModel.continueTrackingCycle(q) },
                        onToggleMarkedUsed = { q, isUsed -> viewModel.toggleQuotaMarkedUsed(q.id, isUsed) },
                        onLogCreditTransaction = { q, s, a, src, d -> viewModel.logCreditTransaction(q, s, a, src, d) },
                        onLogUsage = { q, a -> viewModel.logUsage(q, a) },
                        onUpdateQuota = { q -> viewModel.updateQuota(q) },
                        onDeleteService = { s -> viewModel.deleteService(s) },
                        onOpenAddSubscription = { isAddSubscriptionWizardOpen = true }
                    )

                    NavScreen.SUBSCRIPTIONS -> SubscriptionsScreen(
                        providersWithPlans = providersWithPlans,
                        onUpdateServiceVisibility = { id, vis -> viewModel.updateServiceVisibility(id, vis) },
                        onUpdateServiceTracking = { id, tr -> viewModel.updateServiceTracking(id, tr) },
                        onDeletePlan = { plan -> viewModel.deletePlan(plan) },
                        onDeleteService = { service -> viewModel.deleteService(service) },
                        onUpdateQuota = { quota -> viewModel.updateQuota(quota) },
                        onOpenAddSubscription = { isAddSubscriptionWizardOpen = true }
                    )

                    NavScreen.SERVICES -> ServicesSearchScreen(
                        providersWithPlans = providersWithPlans,
                        onUpdateServiceVisibility = { id, vis -> viewModel.updateServiceVisibility(id, vis) },
                        onUpdateServiceTracking = { id, tr -> viewModel.updateServiceTracking(id, tr) },
                        onUpdateQuota = { quota -> viewModel.updateQuota(quota) },
                        onDeleteService = { service -> viewModel.deleteService(service) }
                    )

                    NavScreen.HISTORY -> UsageHistoryScreen(
                        cycles = cyclesHistory,
                        creditTransactions = creditTransactions
                    )
                }
            }

            if (isAddSubscriptionWizardOpen) {
                AddSubscriptionWizardDialog(
                    onDismiss = { isAddSubscriptionWizardOpen = false },
                    onAddTemplateSubscription = { provider, plan, selectedServices, preset, customProv, customPlan ->
                        viewModel.addSubscriptionFromTemplate(
                            templateProvider = provider,
                            templatePlan = plan,
                            selectedServiceKeys = selectedServices,
                            preset = preset,
                            customProviderName = customProv,
                            customPlanName = customPlan
                        )
                    },
                    onAddCustomSubscription = { prov, plan, svc, cat, qName, qType, limit, unit, duration ->
                        viewModel.addCustomSubscription(
                            providerName = prov,
                            planName = plan,
                            serviceName = svc,
                            category = cat,
                            quotaName = qName,
                            quotaType = qType,
                            totalLimit = limit,
                            unit = unit,
                            cycleDurationHours = duration
                        )
                    }
                )
            }
        }
    }
}
