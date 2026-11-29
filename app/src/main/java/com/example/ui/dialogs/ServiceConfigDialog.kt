package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuotaEntity
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ServiceConfigDialog(
    serviceName: String,
    quota: QuotaEntity,
    onDismiss: () -> Unit,
    onSaveQuota: (QuotaEntity) -> Unit
) {
    val draft = remember(quota.id, quota.expectedEndEpochMs) {
        QuotaResetDraftState(quota)
    }

    val displayFormat = remember { SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()) }
    val now = System.currentTimeMillis()
    val remainingMillis = draft.expectedEndEpochMs - now

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "EDIT RESET TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryTeal,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$serviceName • ${quota.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Current Reset Countdown Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceContainerHigh)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            text = "Target Reset Schedule",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val resetStatusText = if (remainingMillis > 0) {
                        val hours = remainingMillis / (3600 * 1000)
                        val mins = (remainingMillis % (3600 * 1000)) / (60 * 1000)
                        "Resets in ${hours}h ${mins}m\n${displayFormat.format(Date(draft.expectedEndEpochMs))}"
                    } else {
                        "Cycle ended at ${displayFormat.format(Date(draft.expectedEndEpochMs))}"
                    }

                    Text(
                        text = resetStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (remainingMillis > 0) AccentElectricCyan else Terracotta,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp
                    )
                }

                // Stacked Full-Width Date & Time Fields so text never clips or overflows
                OutlinedTextField(
                    value = draft.dateStr,
                    onValueChange = {
                        draft.dateStr = it
                        draft.syncFromDateTimeStrings()
                    },
                    label = { Text("Reset Date (YYYY-MM-DD)") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PrimaryTeal
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quota_reset_date_${quota.id}"),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = draft.timeStr,
                    onValueChange = {
                        draft.timeStr = it
                        draft.syncFromDateTimeStrings()
                    },
                    label = { Text("Reset Time (24h HH:mm)") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PrimaryTeal
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quota_reset_time_${quota.id}"),
                    shape = RoundedCornerShape(10.dp)
                )

                // Quick Adjust Chips in a clean 2-column grid
                Text(
                    text = "QUICK ADJUST RESET TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickTimeChip(
                            label = "+1 Hour",
                            modifier = Modifier.weight(1f)
                        ) {
                            draft.updateTimestamp(draft.expectedEndEpochMs + 3600 * 1000L)
                        }
                        QuickTimeChip(
                            label = "+5 Hours",
                            modifier = Modifier.weight(1f)
                        ) {
                            draft.updateTimestamp(draft.expectedEndEpochMs + 5 * 3600 * 1000L)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickTimeChip(
                            label = "+24 Hours",
                            modifier = Modifier.weight(1f)
                        ) {
                            draft.updateTimestamp(draft.expectedEndEpochMs + 24 * 3600 * 1000L)
                        }
                        val cycleHrs = quota.cycleDurationHours.toInt().coerceAtLeast(1)
                        QuickTimeChip(
                            label = "Restart (${cycleHrs}h)",
                            modifier = Modifier.weight(1f)
                        ) {
                            val durationMs = (quota.cycleDurationHours * 3600 * 1000L).toLong()
                            draft.updateTimestamp(System.currentTimeMillis() + durationMs)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveQuota(draft.buildUpdatedQuota(quota))
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                modifier = Modifier.testTag("apply_service_config")
            ) {
                Text("Save")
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
 * State holder for editing a single quota's reset date & time (cycle duration remains fixed).
 */
private class QuotaResetDraftState(quota: QuotaEntity) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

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
        val durationMs = (original.cycleDurationHours * 3600 * 1000L).toLong().coerceAtLeast(60_000L)
        return original.copy(
            referenceStartEpochMs = expectedEndEpochMs - durationMs,
            expectedEndEpochMs = expectedEndEpochMs
        )
    }
}

@Composable
private fun QuickTimeChip(
    label: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) PrimaryTeal.copy(alpha = 0.28f) else PrimaryTeal.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) PrimaryTeal else PrimaryTeal.copy(alpha = 0.35f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryTeal,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun ReminderTimeConfigDialog(
    serviceName: String,
    quota: QuotaEntity,
    onDismiss: () -> Unit,
    onSaveQuota: (QuotaEntity) -> Unit
) {
    var minutesInput by remember(quota.id, quota.reminderLeadMinutes) {
        mutableStateOf(quota.reminderLeadMinutes.toString())
    }
    val parsedMinutes = minutesInput.toIntOrNull()?.coerceIn(1, 10080) ?: 30

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "EDIT REMINDER TIMER",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryTeal,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$serviceName • ${quota.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(4)
                        minutesInput = digitsOnly
                    },
                    label = { Text("Remind before reset (minutes)") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = PrimaryTeal
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quota_reminder_minutes_${quota.id}"),
                    shape = RoundedCornerShape(10.dp)
                )

                Text(
                    text = "QUICK PRESETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickTimeChip(
                            label = "10 Mins",
                            isSelected = parsedMinutes == 10,
                            modifier = Modifier.weight(1f)
                        ) {
                            minutesInput = "10"
                        }
                        QuickTimeChip(
                            label = "15 Mins",
                            isSelected = parsedMinutes == 15,
                            modifier = Modifier.weight(1f)
                        ) {
                            minutesInput = "15"
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickTimeChip(
                            label = "30 Mins (Default)",
                            isSelected = parsedMinutes == 30,
                            modifier = Modifier.weight(1f)
                        ) {
                            minutesInput = "30"
                        }
                        QuickTimeChip(
                            label = "60 Mins",
                            isSelected = parsedMinutes == 60,
                            modifier = Modifier.weight(1f)
                        ) {
                            minutesInput = "60"
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveQuota(
                        quota.copy(
                            reminderLeadMinutes = parsedMinutes,
                            reminderTriggeredForCycleEndMs = 0L
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                modifier = Modifier.testTag("apply_reminder_time_config")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
