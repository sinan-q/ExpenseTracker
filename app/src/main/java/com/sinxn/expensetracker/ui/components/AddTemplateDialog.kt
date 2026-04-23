package com.sinxn.expensetracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Reusable dialog for adding a new Regex template.
 * Used in both the Onboarding TemplateSetup screen and the Settings screen.
 */
@Composable
fun AddTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: (bankName: String, regexPattern: String) -> Unit
) {
    var bankName by remember { mutableStateOf("") }
    var regexPattern by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Template") },
        text = {
            Column {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank / Service Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = regexPattern,
                    onValueChange = { regexPattern = it },
                    label = { Text("Regex Pattern") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        Text("Use named groups: (?P<amount>...), (?P<merchant>...), (?P<account>...)")
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(bankName.trim(), regexPattern.trim()) },
                enabled = bankName.isNotBlank() && regexPattern.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
