package com.sinxn.expensetracker.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.ui.components.AddTemplateDialog
import com.sinxn.expensetracker.ui.components.RegexTemplateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSync: () -> Unit,
    onNavigateToTemplateBuilder: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<RegexTemplateEntity?>(null) }

    if (showAddDialog) {
        AddTemplateDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { bankName, regex ->
                viewModel.addTemplate(bankName, regex)
                showAddDialog = false
            }
        )
    }

    editingTemplate?.let { template ->
        AddTemplateDialog(
            onDismiss = { editingTemplate = null },
            onConfirm = { bankName, regex ->
                viewModel.updateTemplate(template, bankName, regex)
                editingTemplate = null
            },
            initialBankName = template.bankName,
            initialRegexPattern = template.regexPattern,
            title = "Edit Template",
            confirmLabel = "Save"
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = "Add") },
                text = { Text("Add Template") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Text(
                text = "SMS Parsing Templates",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.primary
            )
            
            Text(
                text = "These regex templates are used to automatically extract expense details from incoming SMS messages.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            FilledTonalButton(
                onClick = onNavigateToTemplateBuilder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Template From Sample SMS")
            }

            Spacer(modifier = Modifier.height(8.dp))

            FilledTonalButton(
                onClick = onNavigateToSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync Existing Messages")
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp) // room for FAB
            ) {
                items(templates, key = { it.id }) { template ->
                    RegexTemplateCard(
                        template = template,
                        onToggle = { isActive ->
                            viewModel.toggleTemplateActiveState(template, isActive)
                        },
                        onEdit = {
                            editingTemplate = template
                        },
                        onDelete = {
                            viewModel.deleteTemplate(template)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
