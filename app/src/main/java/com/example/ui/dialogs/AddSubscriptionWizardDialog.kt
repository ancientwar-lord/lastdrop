package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.QuotaType
import com.example.data.model.UsagePreset
import com.example.data.templates.ProviderTemplates
import com.example.data.templates.TemplatePlan
import com.example.data.templates.TemplateProvider
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

@Composable
fun AddSubscriptionWizardDialog(
    onDismiss: () -> Unit,
    onAddTemplateSubscription: (
        provider: TemplateProvider?,
        plan: TemplatePlan,
        selectedServices: Set<String>,
        preset: UsagePreset,
        customProviderName: String,
        customPlanName: String
    ) -> Unit,
    onAddCustomSubscription: (
        providerName: String,
        planName: String,
        serviceName: String,
        category: String,
        quotaName: String,
        quotaType: QuotaType,
        totalLimit: Double,
        unit: String,
        cycleDurationHours: Double
    ) -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1: Select Plan, 2: Select Services, 3: Presets, 4: Custom Form
    var selectedProvider by remember { mutableStateOf<TemplateProvider?>(null) }
    var selectedPlan by remember { mutableStateOf<TemplatePlan?>(null) }
    val selectedServiceKeys = remember { mutableStateListOf<String>() }
    var selectedPreset by remember { mutableStateOf(UsagePreset.DEVELOPER) }
    var searchQuery by remember { mutableStateOf("") }

    // Custom Plan Form fields
    var customProviderName by remember { mutableStateOf("") }
    var customPlanName by remember { mutableStateOf("") }
    var customServiceName by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("AI & LLM") }
    var customQuotaName by remember { mutableStateOf("5-hour quota") }
    var customQuotaType by remember { mutableStateOf(QuotaType.ROLLING_WINDOW) }
    var customTotalLimitStr by remember { mutableStateOf("100") }
    var customUnit by remember { mutableStateOf("%") }
    var customDurationHoursStr by remember { mutableStateOf("5") }

    val activePlan = selectedPlan

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (step) {
                                1 -> "ADD SUBSCRIPTION"
                                2 -> "TRACKING SELECTION"
                                3 -> "USAGE PRESET"
                                else -> "CUSTOM SUBSCRIPTION"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryTeal,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = when (step) {
                                1 -> "Select a Provider & Plan"
                                2 -> "${activePlan?.name ?: "Plan"} Benefits"
                                3 -> "How do you mainly use this?"
                                else -> "Configure Custom Limits"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Step Indicator Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 1..3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (step >= i) PrimaryTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // STEP 1: Select Plan
                if (step == 1) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search subscriptions...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProviderTemplates.ALL_PROVIDERS.forEach { provider ->
                            val matchingPlans = provider.plans.filter {
                                searchQuery.isBlank() ||
                                        it.name.contains(searchQuery, ignoreCase = true) ||
                                        provider.name.contains(searchQuery, ignoreCase = true)
                            }

                            if (matchingPlans.isNotEmpty()) {
                                item {
                                    Text(
                                        text = provider.name.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                                    )
                                }

                                items(matchingPlans) { plan ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedProvider = provider
                                                selectedPlan = plan
                                                selectedServiceKeys.clear()
                                                selectedServiceKeys.addAll(plan.services.map { it.idKey })
                                                step = 2
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (selectedPlan == plan) PrimaryTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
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
                                                    text = plan.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${plan.services.size} benefits & quota trackers",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                Icons.Default.ArrowForward,
                                                contentDescription = null,
                                                tint = PrimaryTeal,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "OTHER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { step = 4 },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("+ Add Custom Subscription")
                            }
                        }
                    }
                }

                // STEP 2: Select Services / Benefits to track
                if (step == 2 && activePlan != null) {
                    Text(
                        text = "What would you like to track?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activePlan.services) { service ->
                            val isChecked = selectedServiceKeys.contains(service.idKey)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) selectedServiceKeys.remove(service.idKey)
                                        else selectedServiceKeys.add(service.idKey)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChecked) SurfaceContainerHigh else SurfaceContainer
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isChecked) PrimaryTeal.copy(alpha = 0.5f) else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedServiceKeys.add(service.idKey)
                                            else selectedServiceKeys.remove(service.idKey)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = PrimaryTeal)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = service.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = service.quotas.joinToString(" • ") { it.name },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { step = 1 }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }

                        Button(
                            onClick = { step = 3 },
                            enabled = selectedServiceKeys.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                            modifier = Modifier.testTag("continue_to_presets")
                        ) {
                            Text("Continue (${selectedServiceKeys.size})")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // STEP 3: Presets Selection
                if (step == 3 && activePlan != null) {
                    Text(
                        text = "Usage presets configure which items appear on your main dashboard vs collapsed under 'Show More'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(UsagePreset.values()) { preset ->
                            val isSelected = selectedPreset == preset
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPreset = preset },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) SurfaceContainerHigh else SurfaceContainer
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) PrimaryTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedPreset = preset },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryTeal)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { step = 2 }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }

                        Button(
                            onClick = {
                                onAddTemplateSubscription(
                                    selectedProvider,
                                    activePlan,
                                    selectedServiceKeys.toSet(),
                                    selectedPreset,
                                    "",
                                    ""
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                            modifier = Modifier.testTag("finish_add_subscription")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Tracker")
                        }
                    }
                }

                // STEP 4: Custom Subscription Form
                if (step == 4) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = customProviderName,
                                onValueChange = { customProviderName = it },
                                label = { Text("Provider Name") },
                                placeholder = { Text("e.g. OpenAI / Anthropic / AWS") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = customPlanName,
                                onValueChange = { customPlanName = it },
                                label = { Text("Plan Name") },
                                placeholder = { Text("e.g. Team Tier / Pro") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = customServiceName,
                                onValueChange = { customServiceName = it },
                                label = { Text("Service / Benefit Name") },
                                placeholder = { Text("e.g. Claude 3.7 Sonnet / Midjourney") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = customQuotaName,
                                onValueChange = { customQuotaName = it },
                                label = { Text("Quota / Quota Window Name") },
                                placeholder = { Text("e.g. 5-hour limit / Monthly Fast Hours") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customTotalLimitStr,
                                    onValueChange = { customTotalLimitStr = it },
                                    label = { Text("Total Limit") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customUnit,
                                    onValueChange = { customUnit = it },
                                    label = { Text("Unit (%, credits, GB)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = customDurationHoursStr,
                                onValueChange = { customDurationHoursStr = it },
                                label = { Text("Cycle Duration (Hours, e.g. 5, 24, 168, 720)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { step = 1 }) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                val limit = customTotalLimitStr.toDoubleOrNull() ?: 100.0
                                val duration = customDurationHoursStr.toDoubleOrNull() ?: 24.0
                                onAddCustomSubscription(
                                    customProviderName.ifBlank { "Custom Provider" },
                                    customPlanName.ifBlank { "Custom Plan" },
                                    customServiceName.ifBlank { "Custom Service" },
                                    customCategory,
                                    customQuotaName.ifBlank { "Quota" },
                                    customQuotaType,
                                    limit,
                                    customUnit.ifBlank { "%" },
                                    duration
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
                        ) {
                            Text("Create Custom Plan")
                        }
                    }
                }
            }
        }
    }
}
