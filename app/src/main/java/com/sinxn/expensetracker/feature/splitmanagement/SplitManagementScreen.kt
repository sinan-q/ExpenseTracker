package com.sinxn.expensetracker.feature.splitmanagement

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinxn.expensetracker.core.model.ContactEntity
import com.sinxn.expensetracker.core.model.TransactionSplitEntity
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitManagementScreen(
    onNavigateBack: () -> Unit,
    viewModel: SplitManagementViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val members by viewModel.members.collectAsStateWithLifecycle()
    val splitEqually by viewModel.splitEqually.collectAsStateWithLifecycle()
    val transactionAmount by viewModel.transactionAmount.collectAsStateWithLifecycle()
    val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()

    var showContactPicker by remember { mutableStateOf(false) }
    var showDistributeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Split Bill") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.saveSplits { onNavigateBack() } },
                        enabled = members.size >= 2
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .padding(paddingValues)
        ) {
            // --- Header: Transaction Total & Split Summary ---
            SplitSummaryHeader(
                transactionAmount = transactionAmount,
                totalSplit = members.sumOf { it.amount },
                memberCount = members.size
            )

            // --- Equal Split Toggle ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Split equally", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = splitEqually,
                        onCheckedChange = { viewModel.toggleSplitEqually(it) }
                    )
                }
            }


            // --- Members List ---
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(members, key = { it.contactId }) { member ->
                    SplitMemberCard(
                        member = member,
                        isEqualSplit = splitEqually,
                        onAmountChange = { amount ->
                            viewModel.updateMemberAmount(member.contactId, amount)
                        },
                        onTogglePaid = { viewModel.toggleMemberPaid(member.contactId) },
                        onRemove = { viewModel.removeMember(member.contactId) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { showContactPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add person")
                    }
                    Spacer(modifier = Modifier.height(4.dp))

                    AnimatedVisibility(visible = !splitEqually) {
                        OutlinedButton(
                            onClick = { showDistributeSheet = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Distribute Extra Amount")
                        }
                    }
                }
            }
        }
    }

    // --- Contact Picker Bottom Sheet ---
    if (showContactPicker) {
        ContactPickerSheet(
            contacts = allContacts,
            existingMemberIds = members.map { it.contactId }.toSet(),
            onSelectContact = { contact ->
                viewModel.addMember(contact)
                showContactPicker = false
            },
            onAddMe = {
                viewModel.addMeMember()
                showContactPicker = false
            },
            onCreateContact = { firstName, lastName ->
                viewModel.createAndAddContact(firstName, lastName)
                showContactPicker = false
            },
            onDismiss = { showContactPicker = false }
        )
    }

    // --- Distribute Extra Bottom Sheet ---
    if (showDistributeSheet) {
        val totalSplit = members.sumOf { it.amount }
        val remaining = transactionAmount - totalSplit
        DistributeExtraBottomSheet(
            remainingBalance = remaining,
            onApply = { amountOrPercentage, type, method ->
                viewModel.distributeExtraAmount(amountOrPercentage, type, method)
                showDistributeSheet = false
            },
            onDismiss = { showDistributeSheet = false }
        )
    }
}

// --- Header composable ---

@Composable
private fun SplitSummaryHeader(
    transactionAmount: Double,
    totalSplit: Double,
    memberCount: Int
) {
    val difference = transactionAmount - totalSplit
    val isBalanced = Math.abs(difference) < 0.01

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Transaction Total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Text(
                text = "Rs. ${String.format(LocalLocale.current.platformLocale, "%.2f", transactionAmount)}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Split among", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    Text("$memberCount people", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    Text(
                        text = if (isBalanced) "Balanced" else "Rs. ${String.format(LocalLocale.current.platformLocale, "%.2f", difference)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = if (isBalanced) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// --- Member Card ---

@Composable
private fun SplitMemberCard(
    member: SplitMember,
    isEqualSplit: Boolean,
    onAmountChange: (Double) -> Unit,
    onTogglePaid: () -> Unit,
    onRemove: () -> Unit
) {
    val isMe = member.contactId == TransactionSplitEntity.ME_CONTACT_ID
    val displayName = if (isMe) "Me" else buildString {
        append(member.firstName)
        member.lastName?.let { if (it.isNotBlank()) append(" $it") }
    }
    val initials = if (isMe) "Me" else buildString {
        append(member.firstName.firstOrNull()?.uppercaseChar() ?: '?')
        member.lastName?.firstOrNull()?.let { append(it.uppercaseChar()) }
    }

    var amountText by remember {
        mutableStateOf(if (member.amount == 0.0) "" else String.format(Locale.getDefault(), "%.2f", member.amount))
    }

    // Sync from external changes (e.g. recalculateEqualSplit or distributeExtraAmount)
    // but only if the change is significant and doesn't match our current input
    LaunchedEffect(member.amount) {
        val parsed = amountText.toDoubleOrNull() ?: 0.0
        if (Math.abs(parsed - member.amount) > 0.001) {
            amountText = if (member.amount == 0.0) "" else String.format(Locale.getDefault(), "%.2f", member.amount)
        }
    }

    // Force update when equal split mode changes
    LaunchedEffect(isEqualSplit) {
        amountText = if (member.amount == 0.0 && !isEqualSplit) "" else String.format(Locale.getDefault(), "%.2f", member.amount)
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (!isMe) Modifier
                                .clip(MaterialTheme.shapes.extraLarge)
                                .clickable { onTogglePaid() }
                            else Modifier
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                
                if (isMe || member.isPaid) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Paid",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isMe) {
                    Text(
                        text = if (member.isPaid) "Paid" else "Unpaid",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (member.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount field
            OutlinedTextField(
                value = amountText,
                onValueChange = { newValue ->
                    // Allow only valid decimal input
                    if (newValue.isEmpty() || newValue.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = newValue
                        val parsed = newValue.toDoubleOrNull() ?: 0.0
                        onAmountChange(parsed)
                    }
                },
                modifier = Modifier.width(100.dp),
                enabled = !isEqualSplit,
                textStyle = MaterialTheme.typography.bodyMedium,
                prefix = { Text("Rs.", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    disabledPrefixColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )



            // Remove button
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// --- Contact Picker Bottom Sheet ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContactPickerSheet(
    contacts: List<ContactEntity>,
    existingMemberIds: Set<Long>,
    onSelectContact: (ContactEntity) -> Unit,
    onAddMe: () -> Unit,
    onCreateContact: (firstName: String, lastName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var showCreateForm by remember { mutableStateOf(false) }

    val filteredContacts = remember(contacts, searchQuery, existingMemberIds) {
        contacts
            .filter { it.id !in existingMemberIds }
            .filter { contact ->
                if (searchQuery.isBlank()) true
                else {
                    val fullName = "${contact.firstName} ${contact.lastName ?: ""}".trim()
                    fullName.contains(searchQuery, ignoreCase = true)
                }
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Add Person",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search contacts...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Create new contact form
            AnimatedVisibility(visible = showCreateForm) {
                CreateContactForm(
                    onCreateContact = { firstName, lastName ->
                        onCreateContact(firstName, lastName)
                        showCreateForm = false
                    },
                    onCancel = { showCreateForm = false }
                )
            }

            // Contact list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Add "Me" option if not present
                if (TransactionSplitEntity.ME_CONTACT_ID !in existingMemberIds && !showCreateForm) {
                    item {
                        ListItem(
                            headlineContent = { Text("Me", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Me",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAddMe() }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }

                // Create new contact button
                if (!showCreateForm) {
                    item {
                        ListItem(
                            headlineContent = { Text("Create new contact", color = MaterialTheme.colorScheme.primary) },
                            leadingContent = {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showCreateForm = true }
                        )
                    }
                }

                if (filteredContacts.isEmpty() && !showCreateForm) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (contacts.isEmpty()) "No contacts yet" else "No matching contacts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(filteredContacts, key = { it.id }) { contact ->
                    val fullName = buildString {
                        append(contact.firstName)
                        contact.lastName?.let { if (it.isNotBlank()) append(" $it") }
                    }
                    val initials = buildString {
                        append(contact.firstName.firstOrNull()?.uppercaseChar() ?: '?')
                        contact.lastName?.firstOrNull()?.let { append(it.uppercaseChar()) }
                    }

                    ListItem(
                        headlineContent = {
                            Text(fullName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingContent = {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectContact(contact) }
                    )
                }
            }
        }
    }
}

// --- Create Contact Form ---

@Composable
private fun CreateContactForm(
    onCreateContact: (firstName: String, lastName: String?) -> Unit,
    onCancel: () -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "New Contact",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("First Name *") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Last Name") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onCreateContact(firstName, lastName.ifBlank { null })
                    },
                    enabled = firstName.isNotBlank()
                ) {
                    Text("Add")
                }
            }
        }
    }
}

// --- Distribute Extra Amount Bottom Sheet ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DistributeExtraBottomSheet(
    remainingBalance: Double,
    onApply: (amountOrPercentage: Double, type: SplitManagementViewModel.DistributeType, method: SplitManagementViewModel.DistributeMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var distributeType by remember { mutableStateOf(SplitManagementViewModel.DistributeType.FIXED) }
    var distributeMethod by remember { mutableStateOf(SplitManagementViewModel.DistributeMethod.PROPORTIONALLY) }

    // Prefill fixed amount with remaining balance if > 0, else empty
    var amountText by remember { 
        val formatted = if (Math.abs(remainingBalance) > 0.001) String.format(Locale.getDefault(), "%.2f", remainingBalance) else ""
        mutableStateOf(formatted)
    }
    var percentageText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Distribute Extra Amount",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Amount Type Selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                val fixedSelected = distributeType == SplitManagementViewModel.DistributeType.FIXED
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (fixedSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { distributeType = SplitManagementViewModel.DistributeType.FIXED }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Fixed Amount",
                        color = if (fixedSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val percentSelected = distributeType == SplitManagementViewModel.DistributeType.PERCENTAGE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (percentSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { distributeType = SplitManagementViewModel.DistributeType.PERCENTAGE }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Percentage",
                        color = if (percentSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Input Field
            if (distributeType == SplitManagementViewModel.DistributeType.FIXED) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { 
                        if (it.isEmpty() || it == "-" || it.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                            amountText = it 
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount to distribute") },
                    prefix = { Text("Rs. ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                OutlinedTextField(
                    value = percentageText,
                    onValueChange = { 
                        if (it.isEmpty() || it == "-" || it.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                            percentageText = it 
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Percentage to distribute") },
                    trailingIcon = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(visible = distributeType == SplitManagementViewModel.DistributeType.FIXED) {
                Column {
                    Text(
                        "How to distribute?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Method Selection
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { distributeMethod = SplitManagementViewModel.DistributeMethod.PROPORTIONALLY }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = distributeMethod == SplitManagementViewModel.DistributeMethod.PROPORTIONALLY,
                                onClick = { distributeMethod = SplitManagementViewModel.DistributeMethod.PROPORTIONALLY }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Proportionally", style = MaterialTheme.typography.bodyLarge)
                                Text("Based on each person's current share", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { distributeMethod = SplitManagementViewModel.DistributeMethod.EQUALLY }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = distributeMethod == SplitManagementViewModel.DistributeMethod.EQUALLY,
                                onClick = { distributeMethod = SplitManagementViewModel.DistributeMethod.EQUALLY }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Equally", style = MaterialTheme.typography.bodyLarge)
                                Text("Divide evenly among everyone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Apply Button
            val isInputValid = if (distributeType == SplitManagementViewModel.DistributeType.FIXED) {
                val value = amountText.toDoubleOrNull()
                value != null && Math.abs(value) > 0.001
            } else {
                val value = percentageText.toDoubleOrNull()
                value != null && Math.abs(value) > 0.001
            }

            Button(
                onClick = {
                    val value = if (distributeType == SplitManagementViewModel.DistributeType.FIXED) {
                        amountText.toDoubleOrNull() ?: 0.0
                    } else {
                        percentageText.toDoubleOrNull() ?: 0.0
                    }
                    // Force proportional if percentage is selected
                    val finalMethod = if (distributeType == SplitManagementViewModel.DistributeType.PERCENTAGE) {
                        SplitManagementViewModel.DistributeMethod.PROPORTIONALLY
                    } else {
                        distributeMethod
                    }
                    onApply(value, distributeType, finalMethod)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isInputValid,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Apply")
            }
        }
    }
}
