package com.sinxn.expensetracker.feature.templatebuilder

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SmartToy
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
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.feature.sms.SmsParser

// Highlight Colors
private val AmountColor = Color(0xFF4CAF50)
private val MerchantColor = Color(0xFF2196F3)
private val AccountColor = Color(0xFF9C27B0)
private val DynamicColor = Color(0xFFFF9800)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateBuilderScreen(
    onNavigateBack: () -> Unit,
    viewModel: TemplateBuilderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val existingTemplate by viewModel.existingTemplate.collectAsStateWithLifecycle()
    val isEditMode = viewModel.isEditMode
    var accountName by remember { mutableStateOf("") }
    var selectedTabIndex by remember { mutableStateOf(0) }
    
    // Smart Builder State
    var sampleSms by remember { mutableStateOf(TextFieldValue("")) }
    var amountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var merchantSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var accountSelection by remember { mutableStateOf<SampleFieldSelection?>(null) }
    var dynamicSelections by remember { mutableStateOf<List<SampleFieldSelection>>(emptyList()) }

    // Advanced Builder State
    var customRegex by remember { mutableStateOf("") }
    var customSampleSms by remember { mutableStateOf(TextFieldValue("")) }

    // Pre-fill fields when editing an existing template
    LaunchedEffect(existingTemplate) {
        existingTemplate?.let { template ->
            accountName = template.bankName
            customRegex = template.regexPattern
            selectedTabIndex = 1  // Switch to Custom Regex tab to show the existing pattern
        }
    }

    val buildResult = remember(sampleSms.text, amountSelection, merchantSelection, accountSelection, dynamicSelections) {
        SampleRegexBuilder.build(
            sampleSms = sampleSms.text,
            amount = amountSelection,
            merchant = merchantSelection,
            account = accountSelection,
            dynamicParts = dynamicSelections
        )
    }

    val parsedPreviewSmart = remember(sampleSms.text, buildResult.regexPattern) {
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

    val parsedPreviewCustom = remember(customSampleSms, customRegex) {
        if (customSampleSms.text.isNotBlank() && customRegex.isNotBlank()) {
            SmsParser.parse(
                customSampleSms.text,
                listOf(
                    RegexTemplateEntity(
                        bankName = accountName.ifBlank { "Custom Template" },
                        regexPattern = customRegex
                    )
                )
            )
        } else {
            null
        }
    }

    val activeRegexPattern = if (selectedTabIndex == 0) buildResult.regexPattern else customRegex.trim()
    val canSave = accountName.isNotBlank() && when (selectedTabIndex) {
        0 -> buildResult.errorMessage == null && parsedPreviewSmart != null
        else -> customRegex.isNotBlank()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Account" else "Add Account") },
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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Step 1: Account Details
            Column {
                Text(
                    "1. Account Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Account Name (e.g., Chase Bank)") },
                    leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
            // Step 2: Template Builder
            Column {
                Text(
                    "2. Parsing Rules", 
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                SecondaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.Transparent,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Smart Builder") 
                            }
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Custom Regex") 
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (selectedTabIndex == 0) {
                    // Smart Builder UI
                    OutlinedTextField(
                        value = sampleSms,
                        onValueChange = { value ->
                            sampleSms = value
                            amountSelection = amountSelection?.takeIf { it.isInside(value.text) }
                            merchantSelection = merchantSelection?.takeIf { it.isInside(value.text) }
                            accountSelection = accountSelection?.takeIf { it.isInside(value.text) }
                            dynamicSelections = dynamicSelections.filter { it.isInside(value.text) }
                        },
                        visualTransformation = SelectionHighlightTransformation(
                            amountSelection, merchantSelection, accountSelection, dynamicSelections
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        label = { Text("Paste a sample SMS here") },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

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

                    Spacer(modifier = Modifier.height(16.dp))

                    GeneratedRegexCard(
                        regexPattern = buildResult.regexPattern,
                        errorMessage = buildResult.errorMessage,
                        onTestClick = {
                            customRegex = buildResult.regexPattern
                            customSampleSms = sampleSms
                            selectedTabIndex = 1
                        }
                    )
                } else {
                    // Custom Regex UI

                    OutlinedTextField(
                        value = customRegex,
                        onValueChange = { customRegex = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        label = { Text("Regex Pattern") },
                        placeholder = { Text("e.g. (?<amount>\\d+\\.\\d+)") },
                        supportingText = { Text("Named groups: (?<amount>...), (?<merchant>...), (?<account>...)") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text("Live Test", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = customSampleSms,
                        onValueChange = { customSampleSms = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        label = { Text("Paste sample SMS to test") },
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = RegexHighlightTransformation(customRegex)
                    )
                }
            }

            // Step 3: Live Extraction Preview
            Column {
                Text(
                    "3. Live Extraction Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                val activeErrorMessage = if (selectedTabIndex == 0) {
                    buildResult.errorMessage
                } else {
                    if (customRegex.isNotBlank() && customSampleSms.text.isNotBlank() && parsedPreviewCustom == null) "No match found in sample SMS" else null
                }
                
                val activePreview = if (selectedTabIndex == 0) parsedPreviewSmart else parsedPreviewCustom

                ExtractionPreviewCard(
                    errorMessage = activeErrorMessage,
                    amount = activePreview?.amount?.let { String.format(LocalLocale.current.platformLocale, "%.2f", it) },
                    merchant = activePreview?.merchantName,
                    account = activePreview?.accountNumber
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isEditMode) "Update Account" else "Save Account", style = MaterialTheme.typography.titleMedium)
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Highlight text in the SMS above, then tap a button below to assign it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        FieldSelectionButton(
            label = "Amount (Required)",
            color = AmountColor,
            selection = amountSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            validator = { selectedText -> selectedText.matches(Regex("""[\d,.]+""")) },
            invalidMessage = "Amount can contain only numbers, commas, and dots.",
            onInvalidSelection = onInvalidSelection,
            onSelected = onAmountSelected,
            onClear = { onAmountSelected(SampleFieldSelection("", -1, -1)) }
        )
        
        FieldSelectionButton(
            label = "Merchant (Optional)",
            color = MerchantColor,
            selection = merchantSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            onSelected = onMerchantSelected,
            onClear = { onMerchantSelected(SampleFieldSelection("", -1, -1)) }
        )
        
        FieldSelectionButton(
            label = "Account No. (Optional)",
            color = AccountColor,
            selection = accountSelection,
            currentSelection = sampleSms.selection,
            sampleText = sampleSms.text,
            validator = { selectedText -> selectedText.matches(Regex("""\d+""")) },
            invalidMessage = "Account number can contain only numbers.",
            onInvalidSelection = onInvalidSelection,
            onSelected = onAccountSelected,
            onClear = { onAccountSelected(SampleFieldSelection("", -1, -1)) }
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(DynamicColor))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Dynamic / Changing Text",
                style = MaterialTheme.typography.titleSmall,
            )
        }
        Text(
            text = "Highlight variable parts like dates or IDs so the template ignores them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        val currentSelection = sampleSms.selection
        val canUseSelection = !currentSelection.collapsed && currentSelection.min >= 0 && currentSelection.max <= sampleSms.text.length
        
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ignore Selected Text")
        }
        
        AnimatedVisibility(visible = dynamicSelections.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                dynamicSelections.forEach { selection ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selection.value,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDynamicRemoved(selection) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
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
    color: Color,
    selection: SampleFieldSelection?,
    currentSelection: TextRange,
    sampleText: String,
    validator: ((String) -> Boolean)? = null,
    invalidMessage: String? = null,
    onInvalidSelection: (String) -> Unit = {},
    onSelected: (SampleFieldSelection) -> Unit,
    onClear: () -> Unit
) {
    val isSelected = selection != null && selection.value.isNotEmpty()
    val selectedText = selection?.value ?: "Not assigned"
    val canUseSelection = !currentSelection.collapsed && currentSelection.min >= 0 && currentSelection.max <= sampleText.length

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = {
                val selectedValue = sampleText.substring(currentSelection.min, currentSelection.max)
                if (validator != null && !validator(selectedValue)) {
                    onInvalidSelection(invalidMessage ?: "Invalid selection.")
                    return@Button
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
            modifier = Modifier.weight(1f),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = color
            )
        ) {
            Text(label)
        }
        
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                IconButton(onClick = onClear, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GeneratedRegexCard(
    regexPattern: String,
    errorMessage: String?,
    onTestClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Generated Regex:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (regexPattern.isNotBlank()) {
                SelectionContainer {
                    Text(
                        text = regexPattern,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onTestClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test in Custom Regex", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    text = "Highlight SMS parts to generate regex...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExtractionPreviewCard(
    errorMessage: String?,
    amount: String?,
    merchant: String?,
    account: String?
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (amount != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Amount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(amount, style = MaterialTheme.typography.headlineMedium, color = AmountColor, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Merchant", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(merchant ?: "Unknown", style = MaterialTheme.typography.titleMedium, color = MerchantColor)
                        if (account != null) {
                            Text("Account: $account", style = MaterialTheme.typography.bodySmall, color = AccountColor)
                        }
                    }
                }
            } else {
                Text(
                    text = "Awaiting valid inputs to extract data...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun SampleFieldSelection.isInside(value: String): Boolean {
    return start >= 0 && end <= value.length && start < end && value.substring(start, end) == this.value
}

class SelectionHighlightTransformation(
    private val amount: SampleFieldSelection?,
    private val merchant: SampleFieldSelection?,
    private val account: SampleFieldSelection?,
    private val dynamics: List<SampleFieldSelection>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val builder = AnnotatedString.Builder(text.text)
        
        amount?.takeIf { it.isInside(text.text) }?.let { 
            builder.addStyle(SpanStyle(background = AmountColor.copy(alpha = 0.4f)), it.start, it.end) 
        }
        merchant?.takeIf { it.isInside(text.text) }?.let { 
            builder.addStyle(SpanStyle(background = MerchantColor.copy(alpha = 0.4f)), it.start, it.end) 
        }
        account?.takeIf { it.isInside(text.text) }?.let { 
            builder.addStyle(SpanStyle(background = AccountColor.copy(alpha = 0.4f)), it.start, it.end) 
        }
        dynamics.filter { it.isInside(text.text) }.forEach {
            builder.addStyle(SpanStyle(background = DynamicColor.copy(alpha = 0.4f)), it.start, it.end)
        }
        
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

class RegexHighlightTransformation(
    private val regexPattern: String
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val builder = AnnotatedString.Builder(text.text)
        if (regexPattern.isNotBlank()) {
            try {
                val regex = Regex(regexPattern)
                val match = regex.find(text.text)
                if (match != null) {
                    // amount
                    try {
                        match.groups["amount"]?.range?.let {
                            builder.addStyle(SpanStyle(background = AmountColor.copy(alpha = 0.4f)), it.first, it.last + 1)
                        }
                    } catch (e: IllegalArgumentException) {}
                    
                    // merchant
                    try {
                        match.groups["merchant"]?.range?.let {
                            builder.addStyle(SpanStyle(background = MerchantColor.copy(alpha = 0.4f)), it.first, it.last + 1)
                        }
                    } catch (e: IllegalArgumentException) {}
                    
                    // account
                    try {
                        match.groups["account"]?.range?.let {
                            builder.addStyle(SpanStyle(background = AccountColor.copy(alpha = 0.4f)), it.first, it.last + 1)
                        }
                    } catch (e: IllegalArgumentException) {}

                    // dynamic parts (dynamic1, dynamic2, etc.)
                    // We check all groups and highlight the ones starting with "dynamic"
                    // Wait, Kotlin's MatchGroupCollection doesn't allow iterating by name.
                    // We can just iterate through groups by index and if they match a known heuristic or we can try a few indices?
                    // No, wait, if the regex is valid, we can try dynamic1 to dynamic10.
                    for (i in 1..10) {
                        try {
                            match.groups["dynamic${i}"]?.range?.let {
                                builder.addStyle(SpanStyle(background = DynamicColor.copy(alpha = 0.4f)), it.first, it.last + 1)
                            }
                        } catch (e: IllegalArgumentException) {}
                    }
                    
                    // Also try just "dynamic" in case they manually named it that
                    try {
                        match.groups["dynamic"]?.range?.let {
                            builder.addStyle(SpanStyle(background = DynamicColor.copy(alpha = 0.4f)), it.first, it.last + 1)
                        }
                    } catch (e: IllegalArgumentException) {}
                }
            } catch (e: Exception) {
                // Invalid regex, do nothing
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
