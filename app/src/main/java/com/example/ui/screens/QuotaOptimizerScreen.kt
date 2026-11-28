package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CycleType
import com.example.data.model.SubscriptionTool
import com.example.ui.components.CircularCountdownTimer
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotaOptimizerScreen(
    tools: List<SubscriptionTool>,
    currentTimeMs: Long,
    onToggleUsed: (SubscriptionTool) -> Unit,
    onUpdateSchedule: (Long, Int, Int, CycleType) -> Unit,
    onAddTool: (String, String, CycleType, Int, Int, Double) -> Unit,
    onDeleteTool: (SubscriptionTool) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingToolForSchedule by remember { mutableStateOf<SubscriptionTool?>(null) }

    val filteredTools = when (selectedTab) {
        1 -> tools.filter { !it.isUsed }
        2 -> tools.filter { it.isUsed }
        else -> tools
    }

    val totalMonthlyCost = tools.sumOf { it.monthlyCost }
    val readyCount = tools.count { !it.isUsed }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PrimaryTeal,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("add_tool_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Tool")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header Stats Banner
            Spacer(modifier = Modifier.height(12.dp))
            HeaderStatsCard(
                readyCount = readyCount,
                totalCount = tools.size,
                monthlyCost = totalMonthlyCost
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Filter Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = PrimaryTeal,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = AccentElectricCyan
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("All (${tools.size})", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Ready ($readyCount)", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Used (${tools.size - readyCount})", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tools List
            if (filteredTools.isEmpty()) {
                EmptyToolsPlaceholder()
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredTools, key = { it.id }) { tool ->
                        ToolQuotaCard(
                            tool = tool,
                            currentTimeMs = currentTimeMs,
                            onToggleUsed = { onToggleUsed(tool) },
                            onEditSchedule = { editingToolForSchedule = tool },
                            onDelete = { onDeleteTool(tool) }
                        )
                    }
                }
            }
        }
    }

    // Add Tool Dialog
    if (showAddDialog) {
        AddToolDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, category, cycle, hour, minute, cost ->
                onAddTool(name, category, cycle, hour, minute, cost)
                showAddDialog = false
            }
        )
    }

    // Edit Reset Schedule Dialog
    editingToolForSchedule?.let { tool ->
        EditScheduleDialog(
            tool = tool,
            onDismiss = { editingToolForSchedule = null },
            onConfirm = { hour, minute, cycle ->
                onUpdateSchedule(tool.id, hour, minute, cycle)
                editingToolForSchedule = null
            }
        )
    }
}

@Composable
private fun HeaderStatsCard(
    readyCount: Int,
    totalCount: Int,
    monthlyCost: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "RESOURCE & QUOTA OPTIMIZER",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentElectricCyan,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$readyCount of $totalCount Quotas Available",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Maxing ROI on $${String.format("%.0f", monthlyCost)}/mo sub stack",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AccentElectricCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = AccentElectricCyan
                )
            }
        }
    }
}

@Composable
fun ToolQuotaCard(
    tool: SubscriptionTool,
    currentTimeMs: Long,
    onToggleUsed: () -> Unit,
    onEditSchedule: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (tool.isUsed) SuccessGreen.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.12f),
        label = "tool_card_border"
    )

    val iconVector = when (tool.iconName) {
        "auto_awesome" -> Icons.Default.AutoAwesome
        "code" -> Icons.Default.Code
        "palette" -> Icons.Default.Palette
        "psychology" -> Icons.Default.Psychology
        "smart_toy" -> Icons.Default.SmartToy
        else -> Icons.Default.Extension
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_card_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(PrimaryTeal.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = tool.name,
                            tint = PrimaryTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tool.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "• ${tool.cycleType.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentPurple,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Edit schedule icon button
                IconButton(onClick = onEditSchedule) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Schedule",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Tool",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Body with Circular Timer and Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Canvas Countdown Timer
                CircularCountdownTimer(
                    resetTimeMs = tool.resetTime,
                    currentTimeMs = currentTimeMs,
                    cycleType = tool.cycleType,
                    isUsed = tool.isUsed,
                    size = 90.dp,
                    strokeWidth = 7.dp
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tool.quotaDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val resetScheduleLabel = formatResetScheduleTime(tool.dailyResetHour, tool.dailyResetMinute, tool.cycleType)
                    Text(
                        text = "Reset Target: $resetScheduleLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryTeal
                    )

                    // Manual Reset / Mark as Used Toggle Button
                    Button(
                        onClick = onToggleUsed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_used_${tool.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tool.isUsed) SuccessGreen.copy(alpha = 0.2f) else PrimaryTeal,
                            contentColor = if (tool.isUsed) SuccessGreen else MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (tool.isUsed) Icons.Default.CheckCircle else Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (tool.isUsed) "Marked Used" else "Mark as Used",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyToolsPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No tools in this filter",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Tap + to add your daily subscription quotas",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToolDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String, cycle: CycleType, hour: Int, minute: Int, cost: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("AI & Code") }
    var selectedCycle by remember { mutableStateOf(CycleType.DAILY) }
    var hourText by remember { mutableStateOf("0") }
    var minuteText by remember { mutableStateOf("0") }
    var costText by remember { mutableStateOf("20.0") }
    var expandedCycleMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Subscription Tool", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tool Name (e.g. Google AI Studio)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_tool_name_input")
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. AI, Design)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = expandedCycleMenu,
                    onExpandedChange = { expandedCycleMenu = !expandedCycleMenu }
                ) {
                    OutlinedTextField(
                        value = selectedCycle.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Reset Cycle") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCycleMenu) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCycleMenu,
                        onDismissRequest = { expandedCycleMenu = false }
                    ) {
                        CycleType.values().forEach { cycle ->
                            DropdownMenuItem(
                                text = { Text(cycle.name) },
                                onClick = {
                                    selectedCycle = cycle
                                    expandedCycleMenu = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it },
                        label = { Text("Hour (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it },
                        label = { Text("Min (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("Monthly Cost ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 0
                    val minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val cost = costText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        onConfirm(name, category, selectedCycle, hour, minute, cost)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                modifier = Modifier.testTag("confirm_add_tool")
            ) {
                Text("Add Tool")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditScheduleDialog(
    tool: SubscriptionTool,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int, cycle: CycleType) -> Unit
) {
    var hourText by remember { mutableStateOf(tool.dailyResetHour.toString()) }
    var minuteText by remember { mutableStateOf(tool.dailyResetMinute.toString()) }
    var selectedCycle by remember { mutableStateOf(tool.cycleType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Reset Time for ${tool.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Configure when this tool's daily/weekly/monthly quota refreshes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it },
                        label = { Text("Reset Hour (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it },
                        label = { Text("Minute (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    CycleType.values().forEach { cycle ->
                        OutlinedButton(
                            onClick = { selectedCycle = cycle },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedCycle == cycle) PrimaryTeal.copy(alpha = 0.2f) else Color.Transparent,
                                contentColor = if (selectedCycle == cycle) PrimaryTeal else MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(cycle.name, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 0
                    val minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    onConfirm(hour, minute, selectedCycle)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                Text("Save Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatResetScheduleTime(hour: Int, minute: Int, cycleType: CycleType): String {
    val period = if (hour >= 12) "PM" else "AM"
    val formattedHour = if (hour % 12 == 0) 12 else hour % 12
    val formattedMin = String.format("%02d", minute)
    return "$formattedHour:$formattedMin $period (${cycleType.name})"
}
