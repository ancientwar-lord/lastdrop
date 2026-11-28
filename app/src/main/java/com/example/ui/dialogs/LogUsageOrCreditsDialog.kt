package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreditSource
import com.example.data.model.QuotaEntity
import com.example.data.model.QuotaType
import com.example.ui.theme.PrimaryTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogUsageOrCreditsDialog(
    quota: QuotaEntity,
    serviceName: String,
    onDismiss: () -> Unit,
    onConfirmCreditTransaction: (amount: Double, source: CreditSource, description: String) -> Unit,
    onConfirmUsageLog: (amount: Double) -> Unit
) {
    val isCreditBased = quota.quotaType == QuotaType.MONTHLY_CREDITS ||
            quota.quotaType == QuotaType.ONE_TIME_CREDITS

    var amountStr by remember { mutableStateOf(if (isCreditBased) "20" else "10") }
    var description by remember { mutableStateOf("") }
    var selectedSource by remember { mutableStateOf(CreditSource.INCLUDED) }
    var isDeduction by remember { mutableStateOf(true) }
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isCreditBased) "Log Credits: $serviceName" else "Log Usage: $serviceName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = quota.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isCreditBased) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { isDeduction = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDeduction) PrimaryTeal else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Deduct (-)")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { isDeduction = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isDeduction) PrimaryTeal else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Add / Top-up (+)")
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = sourceDropdownExpanded,
                        onExpandedChange = { sourceDropdownExpanded = !sourceDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSource.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Credit Source") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = sourceDropdownExpanded,
                            onDismissRequest = { sourceDropdownExpanded = false }
                        ) {
                            CreditSource.values().forEach { source ->
                                DropdownMenuItem(
                                    text = { Text(source.label) },
                                    onClick = {
                                        selectedSource = source
                                        sourceDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (${quota.unit})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Activity / Note (Optional)") },
                    placeholder = { Text("e.g. Video gen / Model prompt task") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    if (isCreditBased) {
                        val finalAmount = if (isDeduction) -amount else amount
                        onConfirmCreditTransaction(
                            finalAmount,
                            selectedSource,
                            description.ifBlank { if (isDeduction) "Manual credit deduction" else "Manual credit top-up" }
                        )
                    } else {
                        onConfirmUsageLog(amount)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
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
