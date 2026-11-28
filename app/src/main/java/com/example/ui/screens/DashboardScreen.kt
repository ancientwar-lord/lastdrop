package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreditSource
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.QuotaType
import com.example.data.model.ServiceEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.UsageStatus
import com.example.data.model.VisibilityState
import com.example.ui.dialogs.AddSubscriptionWizardDialog
import com.example.ui.dialogs.LogUsageOrCreditsDialog
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta
import com.example.ui.theme.WarningOrange
import com.example.ui.viewmodel.DashboardFilter

@Composable
fun DashboardScreen(
    providersWithPlans: List<ProviderWithPlans>,
    currentFilter: DashboardFilter,
    onSelectFilter: (DashboardFilter) -> Unit,
    onUpdateServiceVisibility: (Long, VisibilityState) -> Unit,
    onUpdateServiceTracking: (Long, Boolean) -> Unit,
    onConfirmQuotaFinished: (QuotaEntity, String, String) -> Unit,
    onContinueTracking: (QuotaEntity) -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit,
    onLogCreditTransaction: (QuotaEntity, String, Double, CreditSource, String) -> Unit,
    onLogUsage: (QuotaEntity, Double) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    onDeleteService: (ServiceEntity) -> Unit,
    onOpenAddSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    var serviceToConfigure by remember { mutableStateOf<Pair<ServiceEntity, List<QuotaEntity>>?>(null) }
    var quotaToLog by remember { mutableStateOf<Pair<QuotaEntity, String>?>(null) }

    // Filter computation
    val filteredProviders = remember(providersWithPlans, currentFilter) {
        providersWithPlans.mapNotNull { providerWithPlans ->
            when (currentFilter) {
                DashboardFilter.ALL -> providerWithPlans
                DashboardFilter.GOOGLE -> if (providerWithPlans.provider.name.contains("Google", ignoreCase = true)) providerWithPlans else null
                DashboardFilter.GITHUB -> if (providerWithPlans.provider.name.contains("GitHub", ignoreCase = true)) providerWithPlans else null
                DashboardFilter.WAITING_NEXT_CYCLE -> {
                    val filteredPlans = providerWithPlans.plans.mapNotNull { planWithServices ->
                        val matchingServices = planWithServices.services.filter { serviceWithQuotas ->
                            serviceWithQuotas.quotas.any { it.isMarkedUsed }
                        }
                        if (matchingServices.isNotEmpty()) planWithServices.copy(services = matchingServices) else null
                    }
                    if (filteredPlans.isNotEmpty()) providerWithPlans.copy(plans = filteredPlans) else null
                }
                DashboardFilter.READY -> {
                    val filteredPlans = providerWithPlans.plans.mapNotNull { planWithServices ->
                        val matchingServices = planWithServices.services.filter { serviceWithQuotas ->
                            serviceWithQuotas.quotas.none { it.isMarkedUsed }
                        }
                        if (matchingServices.isNotEmpty()) planWithServices.copy(services = matchingServices) else null
                    }
                    if (filteredPlans.isNotEmpty()) providerWithPlans.copy(plans = filteredPlans) else null
                }
                DashboardFilter.CREDITS -> {
                    val filteredPlans = providerWithPlans.plans.mapNotNull { planWithServices ->
                        val matchingServices = planWithServices.services.filter { serviceWithQuotas ->
                            serviceWithQuotas.quotas.any { it.quota.quotaType == QuotaType.MONTHLY_CREDITS || it.quota.quotaType == QuotaType.ONE_TIME_CREDITS }
                        }
                        if (matchingServices.isNotEmpty()) planWithServices.copy(services = matchingServices) else null
                    }
                    if (filteredPlans.isNotEmpty()) providerWithPlans.copy(plans = filteredPlans) else null
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddSubscription,
                containerColor = PrimaryTeal,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("fab_add_subscription")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Subscription")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // App Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LASTDROP",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Utilization & Quotas",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Terracotta)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${providersWithPlans.sumOf { it.plans.size }} Active Plans",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Chips Scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardFilter.values().forEach { filter ->
                    val isSelected = currentFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryTeal.copy(alpha = 0.2f),
                            selectedLabelColor = PrimaryTeal
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) PrimaryTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Hierarchy List
            if (filteredProviders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No subscriptions match this filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    filteredProviders.forEach { providerWithPlans ->
                        item(key = "prov_${providerWithPlans.provider.id}") {
                            Text(
                                text = providerWithPlans.provider.name.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                            )
                        }

                        providerWithPlans.plans.forEach { planWithServices ->
                            item(key = "plan_${planWithServices.plan.id}") {
                                PlanContainerSection(
                                    planWithServices = planWithServices,
                                    onOpenConfig = { service, quota ->
                                        serviceToConfigure = Pair(service, quota)
                                    },
                                    onOpenLog = { quota, serviceName ->
                                        quotaToLog = Pair(quota, serviceName)
                                    },
                                    onConfirmFinished = { quota, serviceName ->
                                        onConfirmQuotaFinished(quota, serviceName, "")
                                    },
                                    onContinueTracking = onContinueTracking,
                                    onToggleMarkedUsed = onToggleMarkedUsed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    serviceToConfigure?.let { (service, quotas) ->
        ServiceConfigDialog(
            service = service,
            quotas = quotas,
            onDismiss = { serviceToConfigure = null },
            onSaveServiceVisibility = { vis -> onUpdateServiceVisibility(service.id, vis) },
            onSaveTracking = { tr -> onUpdateServiceTracking(service.id, tr) },
            onSaveQuota = { q -> onUpdateQuota(q) },
            onDeleteService = { onDeleteService(service) }
        )
    }

    quotaToLog?.let { (quota, serviceName) ->
        LogUsageOrCreditsDialog(
            quota = quota,
            serviceName = serviceName,
            onDismiss = { quotaToLog = null },
            onConfirmCreditTransaction = { amount, source, desc ->
                onLogCreditTransaction(quota, serviceName, amount, source, desc)
            },
            onConfirmUsageLog = { amount ->
                onLogUsage(quota, amount)
            }
        )
    }
}

@Composable
private fun PlanContainerSection(
    planWithServices: com.example.data.model.PlanWithServices,
    onOpenConfig: (ServiceEntity, List<QuotaEntity>) -> Unit,
    onOpenLog: (QuotaEntity, String) -> Unit,
    onConfirmFinished: (QuotaEntity, String) -> Unit,
    onContinueTracking: (QuotaEntity) -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit
) {
    var isCollapsedSectionExpanded by remember { mutableStateOf(false) }

    val visibleServices = planWithServices.services.filter { it.service.visibility == VisibilityState.SHOW }
    val collapsedServices = planWithServices.services.filter { it.service.visibility == VisibilityState.COLLAPSED }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Plan Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = planWithServices.plan.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${visibleServices.size} visible • ${collapsedServices.size} collapsed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Visible Service Cards
        visibleServices.forEach { serviceWithQuotas ->
            ServiceCardView(
                serviceWithQuotas = serviceWithQuotas,
                isCollapsedStyle = false,
                onOpenConfig = { onOpenConfig(serviceWithQuotas.service, serviceWithQuotas.quotas.map { it.quota }) },
                onOpenLog = { quota -> onOpenLog(quota, serviceWithQuotas.service.name) },
                onConfirmFinished = { quota -> onConfirmFinished(quota, serviceWithQuotas.service.name) },
                onContinueTracking = onContinueTracking,
                onToggleMarkedUsed = onToggleMarkedUsed
            )
        }

        // Show More Collapsed Section
        if (collapsedServices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = { isCollapsedSectionExpanded = !isCollapsedSectionExpanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_show_more_${planWithServices.plan.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = if (isCollapsedSectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCollapsedSectionExpanded) "Show less" else "Show more · ${collapsedServices.size} services",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = isCollapsedSectionExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    collapsedServices.forEach { serviceWithQuotas ->
                        ServiceCardView(
                            serviceWithQuotas = serviceWithQuotas,
                            isCollapsedStyle = true,
                            onOpenConfig = { onOpenConfig(serviceWithQuotas.service, serviceWithQuotas.quotas.map { it.quota }) },
                            onOpenLog = { quota -> onOpenLog(quota, serviceWithQuotas.service.name) },
                            onConfirmFinished = { quota -> onConfirmFinished(quota, serviceWithQuotas.service.name) },
                            onContinueTracking = onContinueTracking,
                            onToggleMarkedUsed = onToggleMarkedUsed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCardView(
    serviceWithQuotas: ServiceWithQuotas,
    isCollapsedStyle: Boolean,
    onOpenConfig: () -> Unit,
    onOpenLog: (QuotaEntity) -> Unit,
    onConfirmFinished: (QuotaEntity) -> Unit,
    onContinueTracking: (QuotaEntity) -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${serviceWithQuotas.service.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCollapsedStyle) SurfaceContainer.copy(alpha = 0.75f) else SurfaceContainer
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = if (isCollapsedStyle) 0.2f else 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Header Row: Service Name, Category, 3-dot menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = serviceWithQuotas.service.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = serviceWithQuotas.service.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Configure Settings") },
                            onClick = {
                                menuExpanded = false
                                onOpenConfig()
                            }
                        )
                        if (serviceWithQuotas.quotas.isNotEmpty()) {
                            val firstQuota = serviceWithQuotas.quotas.first().quota
                            DropdownMenuItem(
                                text = { Text(if (firstQuota.quotaType == QuotaType.MONTHLY_CREDITS) "Deduct / Top-up Credits" else "Log Usage") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenLog(firstQuota)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quotas list
            serviceWithQuotas.quotas.forEach { quotaDetail ->
                QuotaDetailItem(
                    quotaDetail = quotaDetail,
                    isCollapsedStyle = isCollapsedStyle,
                    onOpenLog = { onOpenLog(quotaDetail.quota) },
                    onToggleMarkedUsed = { isUsed -> onToggleMarkedUsed(quotaDetail.quota, isUsed) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun QuotaDetailItem(
    quotaDetail: QuotaDetail,
    isCollapsedStyle: Boolean,
    onOpenLog: () -> Unit,
    onToggleMarkedUsed: (Boolean) -> Unit
) {
    val quota = quotaDetail.quota
    val animatedProgress by animateFloatAsState(
        targetValue = quotaDetail.timeProgressPct.coerceIn(0f, 1f),
        label = "quotaTimeProgress"
    )

    val hours = quotaDetail.hoursRemaining.toInt()
    val totalSecondsRemaining = quotaDetail.millisRemaining / 1000
    val minutes = ((totalSecondsRemaining % 3600) / 60).toInt()
    val seconds = (totalSecondsRemaining % 60).toInt()

    val formattedCountdown = if (hours >= 24) {
        val days = hours / 24
        val remHours = hours % 24
        "${days}d ${remHours}h ${minutes}m"
    } else {
        String.format("%02dh %02dm %02ds", hours, minutes, seconds)
    }

    val isCyclical = quota.quotaType != QuotaType.ENTITLEMENT &&
            quota.quotaType != QuotaType.ONE_TIME_CREDITS &&
            quota.cycleDurationHours > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (quotaDetail.isMarkedUsed)
                    SurfaceContainerHigh.copy(alpha = 0.85f)
                else
                    SurfaceContainerHigh.copy(alpha = 0.45f)
            )
            .border(
                1.dp,
                if (quotaDetail.isMarkedUsed)
                    AccentElectricCyan.copy(alpha = 0.4f)
                else
                    Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        // Quota Name & Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = quota.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isCyclical) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(${String.format("%.0f", quota.cycleDurationHours)}h cycle)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }

            if (quotaDetail.isMarkedUsed) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AccentElectricCyan.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = AccentElectricCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "WAIT FOR NEXT CYCLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentElectricCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryTeal.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(PrimaryTeal)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (quotaDetail.isMarkedUsed) {
            // "Wait for next cycle" State Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentElectricCyan.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = AccentElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Wait for next cycle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentElectricCyan
                            )
                        }

                        Text(
                            text = "Reset in $formattedCountdown",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Time Progress Bar
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AccentElectricCyan,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Next cycle starts automatically on reset",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(
                            onClick = { onToggleMarkedUsed(false) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "↩ Undo",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            // Normal Active Quota: Time Progress Bar and Timer
            when (quota.quotaType) {
                QuotaType.MONTHLY_CREDITS, QuotaType.ONE_TIME_CREDITS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${String.format("%.0f", quotaDetail.remainingAmount)} / ${String.format("%.0f", quota.totalLimit)} ${quota.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal
                        )
                        Text(
                            text = "Reset in $formattedCountdown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryTeal,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
                QuotaType.CAPACITY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${String.format("%.1f", quota.usedAmount)} / ${String.format("%.1f", quota.totalLimit)} ${quota.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AccentPurple
                        )
                        Text(
                            text = "Reset in $formattedCountdown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AccentPurple,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
                QuotaType.ENTITLEMENT -> {
                    Text(
                        text = "Status: Active Entitlement",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Terracotta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                else -> {
                    // Rolling Window / Weekly / Daily - TIME PROGRESS BAR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = PrimaryTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset in $formattedCountdown",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val timePctInt = (quotaDetail.timeProgressPct * 100).toInt()
                        Text(
                            text = "$timePctInt% time left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryTeal,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Action Row: Mark as Used Button & Credits log
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCyclical) {
                    Button(
                        onClick = { onToggleMarkedUsed(true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryTeal.copy(alpha = 0.2f),
                            contentColor = PrimaryTeal
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_mark_used_${quota.id}")
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Mark as Used",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (quota.quotaType == QuotaType.MONTHLY_CREDITS || quota.quotaType == QuotaType.ONE_TIME_CREDITS) {
                    TextButton(
                        onClick = onOpenLog,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+/- Credits",
                            fontSize = 11.sp,
                            color = PrimaryTeal
                        )
                    }
                }
            }
        }
    }
}
