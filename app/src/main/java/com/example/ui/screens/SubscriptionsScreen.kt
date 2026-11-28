package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlanEntity
import com.example.data.model.PlanWithServices
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.VisibilityState
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta

@Composable
fun SubscriptionsScreen(
    providersWithPlans: List<ProviderWithPlans>,
    onUpdateServiceVisibility: (Long, VisibilityState) -> Unit,
    onUpdateServiceTracking: (Long, Boolean) -> Unit,
    onDeletePlan: (PlanEntity) -> Unit,
    onDeleteService: (ServiceEntity) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    onOpenAddSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    var serviceToConfigure by remember { mutableStateOf<Pair<ServiceEntity, List<QuotaEntity>>?>(null) }
    val expandedPlans = remember { mutableStateMapOf<Long, Boolean>() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddSubscription,
                containerColor = PrimaryTeal,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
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

            // Header
            Text(
                text = "SUBSCRIPTIONS & PLANS",
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryTeal,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Manage Subscribed Services",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                providersWithPlans.forEach { providerWithPlans ->
                    item(key = "prov_sec_${providerWithPlans.provider.id}") {
                        Text(
                            text = "${providerWithPlans.provider.name.uppercase()} ECOSYSTEM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                        )
                    }

                    items(providerWithPlans.plans, key = { "plan_item_${it.plan.id}" }) { planWithServices ->
                        val isExpanded = expandedPlans[planWithServices.plan.id] ?: true

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Plan Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                expandedPlans[planWithServices.plan.id] = !isExpanded
                                            }
                                    ) {
                                        Text(
                                            text = planWithServices.plan.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${planWithServices.services.size} services / quotas included",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onDeletePlan(planWithServices.plan) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Plan",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(onClick = {
                                            expandedPlans[planWithServices.plan.id] = !isExpanded
                                        }) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Spacer(modifier = Modifier.height(8.dp))

                                        planWithServices.services.forEach { serviceWithQuotas ->
                                            val service = serviceWithQuotas.service
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = CardDefaults.cardColors(containerColor = SurfaceContainerHigh)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = service.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = service.category,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontSize = 11.sp
                                                        )
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        // Visibility Badge
                                                        VisibilityBadge(
                                                            visibility = service.visibility,
                                                            onClick = {
                                                                val next = when (service.visibility) {
                                                                    VisibilityState.SHOW -> VisibilityState.COLLAPSED
                                                                    VisibilityState.COLLAPSED -> VisibilityState.HIDDEN
                                                                    VisibilityState.HIDDEN -> VisibilityState.SHOW
                                                                }
                                                                onUpdateServiceVisibility(service.id, next)
                                                            }
                                                        )

                                                        // Tracking Switch
                                                        Switch(
                                                            checked = service.trackingEnabled,
                                                            onCheckedChange = { onUpdateServiceTracking(service.id, it) },
                                                            colors = SwitchDefaults.colors(
                                                                checkedThumbColor = OnPrimaryDark,
                                                                checkedTrackColor = PrimaryTeal,
                                                                checkedBorderColor = PrimaryTeal,
                                                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                uncheckedTrackColor = BackgroundDark,
                                                                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                            )
                                                        )

                                                        IconButton(
                                                            onClick = {
                                                                serviceToConfigure = Pair(
                                                                    service,
                                                                    serviceWithQuotas.quotas.map { it.quota }
                                                                )
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.MoreVert,
                                                                contentDescription = "Options",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
}

@Composable
private fun VisibilityBadge(visibility: VisibilityState, onClick: () -> Unit) {
    val (label, bgColor, textColor) = when (visibility) {
        VisibilityState.SHOW -> Triple("SHOW", PrimaryTeal.copy(alpha = 0.2f), PrimaryTeal)
        VisibilityState.COLLAPSED -> Triple("COLLAPSED", Terracotta.copy(alpha = 0.2f), Terracotta)
        VisibilityState.HIDDEN -> Triple("HIDDEN", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
