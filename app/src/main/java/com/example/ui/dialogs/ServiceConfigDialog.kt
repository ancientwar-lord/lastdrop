package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.VisibilityState
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ServiceConfigDialog(
    service: ServiceEntity,
    quotas: List<QuotaEntity> = emptyList(),
    quota: QuotaEntity? = null,
    onDismiss: () -> Unit,
    onSaveServiceVisibility: (VisibilityState) -> Unit,
    onSaveTracking: (Boolean) -> Unit,
    onSaveQuota: ((QuotaEntity) -> Unit)?,
    onDeleteService: () -> Unit
) {
    var visibility by remember { mutableStateOf(service.visibility) }
    var isTracking by remember { mutableStateOf(service.trackingEnabled) }

    val effectiveQuotas = remember(quotas, quota) {
        if (quotas.isNotEmpty()) quotas else listOfNotNull(quota)
    }

    // Keep draft state for each quota by quotaId
    val quotaDrafts = remember(effectiveQuotas) {
        effectiveQuotas.associate { q ->
            q.id to QuotaDraftState(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SERVICE CONFIGURATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = service.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {
                    onDeleteService()
                    onDismiss()
                }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Service",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Tracking switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Tracking", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Calculate quota usage and countdowns",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isTracking,
                        onCheckedChange = { isTracking = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnPrimaryDark,
                            checkedTrackColor = PrimaryTeal,
                            checkedBorderColor = PrimaryTeal,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = SurfaceContainerHigh,
                            uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                // Visibility Selector
                Column {
                    Text("Dashboard Visibility", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { visibility = VisibilityState.SHOW },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = visibility == VisibilityState.SHOW,
                            onClick = { visibility = VisibilityState.SHOW },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryTeal)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show on Main Dashboard", style = MaterialTheme.typography.bodyMedium)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { visibility = VisibilityState.COLLAPSED },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = visibility == VisibilityState.COLLAPSED,
                            onClick = { visibility = VisibilityState.COLLAPSED },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryTeal)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show Collapsed ('Show More')", style = MaterialTheme.typography.bodyMedium)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { visibility = VisibilityState.HIDDEN },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = visibility == VisibilityState.HIDDEN,
                            onClick = { visibility = VisibilityState.HIDDEN },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryTeal)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hide from Dashboard", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Quota Settings with Editable Reset Time for EACH Quota
                if (effectiveQuotas.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    Text(
                        text = "QUOTA & RESET TIME CONFIGURATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    effectiveQuotas.forEach { quotaItem ->
                        val draft = quotaDrafts[quotaItem.id]
                        if (draft != null) {
                            QuotaConfigItemCard(
                                quota = quotaItem,
                                draft = draft
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveServiceVisibility(visibility)
                    onSaveTracking(isTracking)
                    if (onSaveQuota != null) {
                        effectiveQuotas.forEach { quotaItem ->
                            val draft = quotaDrafts[quotaItem.id]
                            if (draft != null) {
                                val updated = draft.buildUpdatedQuota(quotaItem)
                                onSaveQuota(updated)
                            }
                        }
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                modifier = Modifier.testTag("apply_service_config")
            ) {
                Text("Apply Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * State holder for editing a quota, including total limit, duration, and editable reset date & time.
 */
private class QuotaDraftState(quota: QuotaEntity) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    var totalLimitStr by mutableStateOf(quota.totalLimit.toString())
    var durationHoursStr by mutableStateOf(quota.cycleDurationHours.toString())
    var expectedEndEpochMs by mutableStateOf(quota.expectedEndEpochMs)

    var dateStr by mutableStateOf(dateFormat.format(Date(quota.expectedEndEpochMs)))
    var timeStr by mutableStateOf(timeFormat.format(Date(quota.expectedEndEpochMs)))

    fun updateTimestamp(newEpochMs: Long) {
        expectedEndEpochMs = newEpochMs
        dateStr = dateFormat.format(Date(newEpochMs))
        timeStr = timeFormat.format(Date(newEpochMs))
    }

    fun syncFromDateTimeStrings() {
        try {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val date = parser.parse("$dateStr $timeStr")
            if (date != null) {
                expectedEndEpochMs = date.time
            }
        } catch (_: Exception) {
            // Keep existing timestamp on invalid format
        }
    }

    fun buildUpdatedQuota(original: QuotaEntity): QuotaEntity {
        val limit = totalLimitStr.toDoubleOrNull() ?: original.totalLimit
        val duration = durationHoursStr.toDoubleOrNull() ?: original.cycleDurationHours
        return original.copy(
            totalLimit = limit,
            cycleDurationHours = duration,
            expectedEndEpochMs = expectedEndEpochMs
        )
    }
}

@Composable
private fun QuotaConfigItemCard(
    quota: QuotaEntity,
    draft: QuotaDraftState
) {
    val displayFormat = remember { SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()) }
    val now = System.currentTimeMillis()
    val remainingMillis = draft.expectedEndEpochMs - now

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerHigh),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quota Title & Type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = quota.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryTeal.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = quota.quotaType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Total Limit & Duration Fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft.totalLimitStr,
                    onValueChange = { draft.totalLimitStr = it },
                    label = { Text("Total Limit (${quota.unit})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = draft.durationHoursStr,
                    onValueChange = { draft.durationHoursStr = it },
                    label = { Text("Duration (Hrs)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            // Editable Reset Time Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = AccentElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Editable Reset Time",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Current Target Time display & countdown
                val resetStatusText = if (remainingMillis > 0) {
                    val hours = remainingMillis / (3600 * 1000)
                    val mins = (remainingMillis % (3600 * 1000)) / (60 * 1000)
                    "Resets in ${hours}h ${mins}m (${displayFormat.format(Date(draft.expectedEndEpochMs))})"
                } else {
                    "Cycle ended at ${displayFormat.format(Date(draft.expectedEndEpochMs))} (Due for reset)"
                }

                Text(
                    text = resetStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remainingMillis > 0) AccentElectricCyan else Terracotta,
                    fontWeight = FontWeight.Medium
                )

                // Editable Date and Time Fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.dateStr,
                        onValueChange = {
                            draft.dateStr = it
                            draft.syncFromDateTimeStrings()
                        },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("quota_reset_date_${quota.id}"),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = draft.timeStr,
                        onValueChange = {
                            draft.timeStr = it
                            draft.syncFromDateTimeStrings()
                        },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quota_reset_time_${quota.id}"),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                // Quick Adjustment Pills
                Text(
                    text = "Quick Adjust Reset Time:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickTimeChip(label = "+1h") {
                        draft.updateTimestamp(draft.expectedEndEpochMs + 3600 * 1000)
                    }
                    QuickTimeChip(label = "+5h") {
                        draft.updateTimestamp(draft.expectedEndEpochMs + 5 * 3600 * 1000)
                    }
                    QuickTimeChip(label = "+24h (1 Day)") {
                        draft.updateTimestamp(draft.expectedEndEpochMs + 24 * 3600 * 1000)
                    }
                    QuickTimeChip(label = "Reset Now") {
                        draft.updateTimestamp(System.currentTimeMillis())
                    }
                    val durationHours = draft.durationHoursStr.toDoubleOrNull() ?: quota.cycleDurationHours
                    QuickTimeChip(label = "Full Cycle (${String.format("%.0f", durationHours)}h from now)") {
                        val durationMs = (durationHours * 3600 * 1000).toLong()
                        draft.updateTimestamp(System.currentTimeMillis() + durationMs)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTimeChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = PrimaryTeal.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryTeal,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
