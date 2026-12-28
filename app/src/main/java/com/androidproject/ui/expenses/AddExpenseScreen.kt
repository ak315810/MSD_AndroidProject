package com.androidproject.ui.expenses

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun AddExpenseScreen(
    uiState: AddExpenseUiState,
    onSelectPayer: (String) -> Unit,
    onToggleParticipant: (String) -> Unit,
    onSplitModeChange: (SplitMode) -> Unit,
    onCustomShareChange: (String, String) -> Unit,
    onSaveExpense: (description: String, amount: Double) -> Unit,
    onNavigateBack: () -> Unit,
    onConfirmDuplicate: () -> Unit = {},
    onDismissDuplicate: () -> Unit = {}
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    var isAmountError by rememberSaveable { mutableStateOf(false) }
    var description by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onNavigateBack()
    }

    if (uiState.duplicateWarning != null) {
        AlertDialog(
            onDismissRequest = onDismissDuplicate,
            title = { Text("Possible duplicate expense") },
            text = { Text("A similar expense already exists in this group. Save anyway?") },
            confirmButton = {
                TextButton(onClick = onConfirmDuplicate) { Text("Save anyway") }
            },
            dismissButton = {
                TextButton(onClick = onDismissDuplicate) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Add expense",
            style = MaterialTheme.typography.headlineMedium
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("What are you paying for") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { newValue ->
                if (!newValue.contains("-")) {
                    amountText = newValue
                    isAmountError = newValue.isNotEmpty() && parseAmount(newValue) == null
                }
            },
            label = { Text("Amount") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = isAmountError,
            supportingText = {
                if (isAmountError) {
                    Text("Enter correct positive number")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (uiState.members.isNotEmpty()) {
            Text("Paid by", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.members.forEach { memberId ->
                    FilterChip(
                        selected = uiState.selectedPayerId == memberId,
                        onClick = { onSelectPayer(memberId) },
                        label = { Text(memberId) }
                    )
                }
            }

            Text("Split mode", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.splitMode == SplitMode.EQUAL,
                    onClick = { onSplitModeChange(SplitMode.EQUAL) },
                    label = { Text("Equal") }
                )
                FilterChip(
                    selected = uiState.splitMode == SplitMode.CUSTOM,
                    onClick = { onSplitModeChange(SplitMode.CUSTOM) },
                    label = { Text("Custom") }
                )
            }

            Text("Participants", style = MaterialTheme.typography.titleMedium)
            uiState.members.forEach { memberId ->
                val isSelected = uiState.selectedParticipantIds.contains(memberId)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggleParticipant(memberId) }
                        )
                        Text(memberId)
                    }
                    if (isSelected && uiState.splitMode == SplitMode.CUSTOM) {
                        OutlinedTextField(
                            value = uiState.customShares[memberId].orEmpty(),
                            onValueChange = { onCustomShareChange(memberId, it) },
                            label = { Text("Share") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(120.dp),
                            singleLine = true
                        )
                    }
                }
            }
        }

        uiState.errorMessage?.let { error ->
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                val amount = parseAmount(amountText)
                if (amount != null && description.isNotBlank()) {
                    onSaveExpense(description.trim(), amount)
                } else {
                    isAmountError = amount == null
                }
            },
            enabled = description.isNotBlank() && parseAmount(amountText) != null && !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(if (uiState.isSaving) "Saving..." else "Save expense")
        }
    }
}

// Danish keyboards type "12,50", so accept a comma as decimal separator
internal fun parseAmount(text: String): Double? {
    val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    return if (value > 0) value else null
}