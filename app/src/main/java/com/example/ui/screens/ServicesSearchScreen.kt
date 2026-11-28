package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.VisibilityState
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta

@Composable
fun ServicesSearchScreen(
    providersWithPlans: List<ProviderWithPlans>,
    onUpdateServiceVisibility: (Long, VisibilityState) -> Unit,
    onUpdateServiceTracking: (Long, Boolean) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    onDeleteService: (ServiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var serviceToConfigure by remember { mutableStateOf<Pair<ServiceEntity, List<QuotaEntity>>?>(null) }

    // Flatten all services with plan & provider context
    val allServices = remember(providersWithPlans) {
        providersWithPlans.flatMap { provider ->
            provider.plans.flatMap { plan ->
                plan.services
            }
        }
    }

    val categories = remember(allServices) {
        listOf("All") + allServices.map { it.service.category }.distinct()
    }

    val filteredServices = remember(allServices, searchQuery, selectedCategoryFilter) {
        allServices.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                    item.service.name.contains(searchQuery, ignoreCase = true) ||
                    item.planName.contains(searchQuery, ignoreCase = true) ||
                    item.providerName.contains(searchQuery, ignoreCase = true) ||
                    item.service.category.contains(searchQuery, ignoreCase = true)

            val matchesCategory = selectedCategoryFilter == "All" || item.service.category == selectedCategoryFilter

            matchesQuery && matchesCategory
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "SERVICES DIRECTORY",
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryTeal,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Text(
            text = "Search & Visibility Controls",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search services, Gemini, Copilot, credits...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_services_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategoryFilter == category
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategoryFilter = category },
                    label = { Text(category, fontSize = 12.sp) },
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            items(filteredServices, key = { it.service.id }) { serviceWithQuotas ->
                val service = serviceWithQuotas.service
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${serviceWithQuotas.providerName} • ${serviceWithQuotas.planName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (serviceWithQuotas.quotas.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = serviceWithQuotas.quotas.joinToString(" • ") { "${it.quota.name} (${String.format("%.0f", it.remainingPct)}%)" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryTeal,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Visibility Badge toggle
                            VisibilityBadgeItem(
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
                                    uncheckedTrackColor = SurfaceContainerHigh,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            )

                            IconButton(
                                onClick = {
                                    serviceToConfigure = Pair(
                                        service,
                                        serviceWithQuotas.quotas.map { it.quota }
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Configure",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
private fun VisibilityBadgeItem(visibility: VisibilityState, onClick: () -> Unit) {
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
