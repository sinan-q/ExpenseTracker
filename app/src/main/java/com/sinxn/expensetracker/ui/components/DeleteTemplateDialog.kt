package com.sinxn.expensetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.sinxn.expensetracker.core.model.RegexTemplateEntity

@Composable
fun DeleteTemplateDialog(
    template: RegexTemplateEntity,
    onDismiss: () -> Unit,
    onDeleteTemplateOnly: () -> Unit,
    onDeleteWithTransactions: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete account?") },
        text = {
            Text(
                "Deleting ${template.bankName} removes its SMS parsing rule. " +
                    "You can keep existing transactions, or delete transactions matched by this account too."
            )
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDeleteTemplateOnly) {
                    Text("Delete account only")
                }
                TextButton(
                    onClick = onDeleteWithTransactions,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete with transactions")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
