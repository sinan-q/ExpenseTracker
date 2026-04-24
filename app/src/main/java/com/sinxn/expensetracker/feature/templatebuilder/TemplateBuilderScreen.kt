package com.sinxn.expensetracker.feature.templatebuilder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.feature.sms.SmsParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateBuilderScreen(
    onNavigateBack: () -> Unit,
    viewModel: TemplateBuilderViewModel = hiltViewModel()
) {
    var accountName by remember { mutableStateOf("") }
    var sampleSms by remember { mutableStateOf(TextFieldValue("")) }
    var amountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var merchantSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var accountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }

    val buildResult = remember(sampleSms.text, amountSelection, merchantSelection, accountSelection) {
        SampleRegexBuilder.build(
            sampleSms = sampleSms.text,
            amount = amountSelection,
            merchant = merchantSelection,
            account = accountSelection
        )
    }
    val parsedPreview = remember(sampleSms.text, buildResult.regexPattern) {
        if (buildResult.errorMessage == null && buildResult.regexPattern.isNotBlank()) {
            SmsParser.parse(
                sampleSms.text,
                listOf(
                    RegexTemplateEntity(
                        bankName = accountName.ifBlank { "Sample Template" },
                        regexPattern = buildResult.regexPattern
                    )
                )
            )
        } else {
            null
        }
    }
    val canSave = accountName.isNotBlank() && buildResult.errorMessage == null && parsedPreview != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create From Sample") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = accountName,
                onValueChange = { accountName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Account / template name") },
                singleLine = true
            )

            OutlinedTextField(
                value = sampleSms,
                onValueChange = { value ->
                    sampleSms = value
                    amountSelection = amountSelection?.takeIf { it.isInside(value.text) }
                    merchantSelection = merchantSelection?.takeIf { it.isInside(value.text) }
                    accountSelection = accountSelection?.takeIf { it.isInside(value.text) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                label = { Text("Sample SMS") },
                placeholder = { Text("Paste a bank or UPI SMS, then select text and assign it below.") }
            )

            SelectionActions(
                sampleSms = sampleSms,
                amountSelection = amountSelection,
                merchantSelection = merchantSelection,
                accountSelection = accountSelection,
                onAmountSelected = { amountSelection = it },
                onMerchantSelected = { merchantSelection = it },
                onAccountSelected = { accountSelection = it }
            )

            RegexPreviewCard(
                regexPattern = buildResult.regexPattern,
                errorMessage = buildResult.errorMessage,
                amount = parsedPreview?.amount?.toString(),
                merchant = parsedPreview?.merchantName,
                account = parsedPreview?.accountNumber
            )

            Button(
                onClick = {
                    viewModel.saveTemplate(
                        accountName = accountName.trim(),
                        regexPattern = buildResult.regexPattern,
                        onSaved = onNavigateBack
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Template")
            }
        }
    }
}

@Composable
private fun SelectionActions(
    sampleSms: TextFieldValue,
    amountSelection: SampleFieldSelection?,
    merchantSelection: SampleFieldSelection?,
    accountSelection: SampleFieldSelection?,
    onAmountSelected: (SampleFieldSelection) -> Unit,
    onMerchantSelected: (SampleFieldSelection) -> Unit,
    onAccountSelected: (SampleFieldSelection) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Select text in the SMS, then assign it to a field.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FieldSelectionButton(
            label = "Amount",
            selection = amountSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            onSelected = onAmountSelected
        )
        FieldSelectionButton(
            label = "Merchant",
            selection = merchantSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            onSelected = onMerchantSelected
        )
        FieldSelectionButton(
            label = "Account number exact",
            selection = accountSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            onSelected = onAccountSelected
        )
    }
}

@Composable
private fun FieldSelectionButton(
    label: String,
    selection: SampleFieldSelection?,
    currentSelection: TextRange,
    sampleText: String,
    onSelected: (SampleFieldSelection) -> Unit
) {
    val selectedText = selection?.value ?: "Not selected"
    val canUseSelection = !currentSelection.collapsed && currentSelection.min >= 0 && currentSelection.max <= sampleText.length

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = {
                onSelected(
                    SampleFieldSelection(
                        value = sampleText.substring(currentSelection.min, currentSelection.max),
                        start = currentSelection.min,
                        end = currentSelection.max
                    )
                )
            },
            enabled = canUseSelection,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(label)
        }
        Text(
            text = selectedText,
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RegexPreviewCard(
    regexPattern: String,
    errorMessage: String?,
    amount: String?,
    merchant: String?,
    account: String?
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Preview", style = MaterialTheme.typography.titleMedium)
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text("Amount: ${amount ?: "-"}")
                Text("Merchant: ${merchant ?: "-"}")
                Text("Account: ${account ?: "-"}")
                SelectionContainer {
                    Text(
                        text = regexPattern,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun SampleFieldSelection.isInside(value: String): Boolean {
    return start >= 0 && end <= value.length && start < end && value.substring(start, end) == this.value
}
