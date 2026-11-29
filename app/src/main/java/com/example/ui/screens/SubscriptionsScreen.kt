package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlanWithServices
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.VisibilityState
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

@Composable
fun SubscriptionsScreen(
    providersWithPlans: List<ProviderWithPlans>,
    onUpdateServiceVisibility: (Long, VisibilityState) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var quotaToConfigure by remember { mutableStateOf<Pair<String, QuotaEntity>?>(null) }
    var isPlanDropdownExpanded by remember { mutableStateOf(false) }

    val allPlans = remember(providersWithPlans) {
        providersWithPlans.flatMap { it.plans }
    }

    var selectedPlanId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(allPlans) {
        if (allPlans.isEmpty()) {
            selectedPlanId = null
        } else if (selectedPlanId == null || allPlans.none { it.plan.id == selectedPlanId }) {
            selectedPlanId = allPlans.first().plan.id
        }
    }

    val selectedPlanWithServices: PlanWithServices? = remember(allPlans, selectedPlanId) {
        allPlans.find { it.plan.id == selectedPlanId } ?: allPlans.firstOrNull()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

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

            if (selectedPlanWithServices != null) {
                val activePlan = selectedPlanWithServices.plan
                val activeServices = selectedPlanWithServices.services

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPlanDropdownExpanded = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("plan_selector_dropdown")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activePlan.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select Plan",
                                tint = PrimaryTeal,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isPlanDropdownExpanded,
                            onDismissRequest = { isPlanDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.88f)
                        ) {
                            allPlans.forEach { planItem ->
                                val isSelected = planItem.plan.id == activePlan.id
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = planItem.plan.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) PrimaryTeal else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = PrimaryTeal
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedPlanId = planItem.plan.id
                                        isPlanDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SERVICES",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 128.dp)
                ) {
                    items(activeServices, key = { "svc_${it.service.id}" }) { serviceWithQuotas ->
                        val service = serviceWithQuotas.service
                        val isServiceVisible = service.visibility == VisibilityState.SHOW

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerHigh),
                            border = BorderStroke(
                                1.dp,
                                if (isServiceVisible) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = service.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isServiceVisible) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = service.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }

                                    ServiceOnToggleSwitch(
                                        isOn = isServiceVisible,
                                        onToggle = { shouldShow ->
                                            val newVisibility = if (shouldShow) VisibilityState.SHOW else VisibilityState.HIDDEN
                                            onUpdateServiceVisibility(service.id, newVisibility)
                                        },
                                        testTag = "service_hide_show_switch_${service.id}"
                                    )
                                }

                                if (serviceWithQuotas.quotas.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        serviceWithQuotas.quotas.forEach { quotaDetail ->
                                            SubscriptionQuotaRow(
                                                quotaDetail = quotaDetail,
                                                onEditResetTime = {
                                                    quotaToConfigure = Pair(service.name, quotaDetail.quota)
                                                }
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

    quotaToConfigure?.let { (serviceName, quota) ->
        ServiceConfigDialog(
            serviceName = serviceName,
            quota = quota,
            onDismiss = { quotaToConfigure = null },
            onSaveQuota = { updatedQuota -> onUpdateQuota(updatedQuota) }
        )
    }
}

@Composable
private fun SubscriptionQuotaRow(
    quotaDetail: QuotaDetail,
    onEditResetTime: () -> Unit
) {
    val quota = quotaDetail.quota
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceContainer.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = quota.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        if (quota.cycleDurationHours > 0) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Edit ${quota.name} Reset Time",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Reset Time") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = PrimaryTeal
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditResetTime()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceOnToggleSwitch(
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    val trackColor by animateColorAsState(
        targetValue = if (isOn) PrimaryTeal else BackgroundDark,
        animationSpec = tween(220),
        label = "service_toggle_track_color"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isOn)
            PrimaryTeal
        else
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "service_toggle_border_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (isOn)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "service_toggle_thumb_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (isOn)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "service_toggle_text_color"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isOn) 38.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "service_toggle_thumb_offset"
    )

    Box(
        modifier = Modifier
            .width(64.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onToggle(!isOn) }
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isOn) 8.dp else 26.dp,
                    end = if (isOn) 26.dp else 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "On",
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}