package com.sinxn.expensetracker.feature.templatebuilder

import android.widget.Toast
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    var accountName by remember { mutableStateOf("") }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var sampleSms by remember { mutableStateOf(TextFieldValue("")) }
    var customRegex by remember { mutableStateOf("") }
    var amountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var merchantSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var accountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var dynamicSelections by remember { mutableStateOf<List<SampleFieldSelection>>(emptyList()) }

    val buildResult = remember(sampleSms.text, amountSelection, merchantSelection, accountSelection, dynamicSelections) {
        SampleRegexBuilder.build(
            sampleSms = sampleSms.text,
            amount = amountSelection,
            merchant = merchantSelection,
            account = accountSelection,
            dynamicParts = dynamicSelections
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
    val activeRegexPattern = if (selectedTabIndex == 0) buildResult.regexPattern else customRegex.trim()
    val canSave = accountName.isNotBlank() && when (selectedTabIndex) {
        0 -> buildResult.errorMessage == null && parsedPreview != null
        else -> customRegex.isNotBlank()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Account") },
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
                label = { Text("Account name") },
                singleLine = true
            )

            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("From sample") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Custom regex") }
                )
            }

            if (selectedTabIndex == 0) {
                OutlinedTextField(
                    value = sampleSms,
                    onValueChange = { value ->
                        sampleSms = value
                        amountSelection = amountSelection?.takeIf { it.isInside(value.text) }
                        merchantSelection = merchantSelection?.takeIf { it.isInside(value.text) }
                        accountSelection = accountSelection?.takeIf { it.isInside(value.text) }
                        dynamicSelections = dynamicSelections.filter { it.isInside(value.text) }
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
                    dynamicSelections = dynamicSelections,
                    onAmountSelected = { amountSelection = it },
                    onMerchantSelected = { merchantSelection = it },
                    onAccountSelected = { accountSelection = it },
                    onDynamicSelected = { dynamicSelections = dynamicSelections + it },
                    onDynamicRemoved = { dynamicSelections = dynamicSelections - it },
                    onInvalidSelection = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                )

                RegexPreviewCard(
                    regexPattern = buildResult.regexPattern,
                    errorMessage = buildResult.errorMessage,
                    amount = parsedPreview?.amount?.toString(),
                    merchant = parsedPreview?.merchantName,
                    account = parsedPreview?.accountNumber
                )
            } else {
                OutlinedTextField(
                    value = customRegex,
                    onValueChange = { customRegex = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    label = { Text("Regex pattern") },
                    placeholder = { Text("Use named groups: (?<amount>...), (?<merchant>...), (?<account>...)") },
                    supportingText = {
                        Text("Required: amount and merchant. Optional: account.")
                    }
                )
            }

            Button(
                onClick = {
                    viewModel.saveTemplate(
                        accountName = accountName.trim(),
                        regexPattern = activeRegexPattern,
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
    dynamicSelections: List<SampleFieldSelection>,
    onAmountSelected: (SampleFieldSelection) -> Unit,
    onMerchantSelected: (SampleFieldSelection) -> Unit,
    onAccountSelected: (SampleFieldSelection) -> Unit,
    onDynamicSelected: (SampleFieldSelection) -> Unit,
    onDynamicRemoved: (SampleFieldSelection) -> Unit,
    onInvalidSelection: (String) -> Unit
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
            validator = { selectedText ->
                selectedText.matches(Regex("""[\d,.]+"""))
            },
            invalidMessage = "Amount can contain only numbers, commas, and dots.",
            onInvalidSelection = onInvalidSelection,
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
            validator = { selectedText ->
                selectedText.matches(Regex("""\d+"""))
            },
            invalidMessage = "Account number can contain only numbers.",
            onInvalidSelection = onInvalidSelection,
            onSelected = onAccountSelected
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Ignored/Dynamic text",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Select variable parts like dates or IDs to treat them as wildcards.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        val currentSelection = sampleSms.selection
        val canUseSelection = !currentSelection.collapsed && currentSelection.min >= 0 && currentSelection.max <= sampleSms.text.length
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val selectedValue = sampleSms.text.substring(currentSelection.min, currentSelection.max)
                    onDynamicSelected(
                        SampleFieldSelection(
                            value = selectedValue,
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
                Text("Add Dynamic")
            }
        }
        
        if (dynamicSelections.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                dynamicSelections.forEach { selection ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selection.value,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(top = 8.dp)
                        )
                        androidx.compose.material3.TextButton(onClick = { onDynamicRemoved(selection) }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldSelectionButton(
    label: String,
    selection: SampleFieldSelection?,
    currentSelection: TextRange,
    sampleText: String,
    validator: ((String) -> Boolean)? = null,
    invalidMessage: String? = null,
    onInvalidSelection: (String) -> Unit = {},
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
                val selectedValue = sampleText.substring(currentSelection.min, currentSelection.max)
                if (validator != null && !validator(selectedValue)) {
                    onInvalidSelection(invalidMessage ?: "Invalid selection.")
                    return@FilledTonalButton
                }
                onSelected(
                    SampleFieldSelection(
                        value = selectedValue,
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
