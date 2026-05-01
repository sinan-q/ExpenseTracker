package com.sinxn.expensetracker.feature.transactiondetail

import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinxn.expensetracker.core.model.TransactionImageEntity
import com.sinxn.expensetracker.core.model.TransactionSplitEntity
import com.sinxn.expensetracker.core.model.SplitWithContact
import com.sinxn.expensetracker.core.util.CurrencyUtil
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.graphics.toColorInt
import org.osmdroid.views.overlay.Overlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transactionId: Long,
    onNavigateBack: () -> Unit,
    onNavigateToSplitManagement: (Long) -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToMerchant: (Long) -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val transactionState by viewModel.transactionState.collectAsStateWithLifecycle()
    val splits by viewModel.splitsState.collectAsStateWithLifecycle()
    var notesText by remember { mutableStateOf("") }
    var showPhotoOptions by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var fullscreenImage by remember { mutableStateOf<TransactionImageEntity?>(null) }
    var showPhotoDeleteConfirmation by remember { mutableStateOf(false) }
    var showTransactionDeleteConfirmation by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceiptImage(uri)
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.attachReceiptImage(uri, deleteSourceAfterSave = true)
        } else if (uri != null) {
            viewModel.discardTemporaryImage(uri)
        }
        pendingCameraUri = null
    }

    // Update local state when transaction loads
    LaunchedEffect(transactionState) {
        if (transactionState?.transaction?.notes != null && notesText.isEmpty()) {
            notesText = transactionState?.transaction?.notes ?: ""
        }
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    if (showPhotoOptions) {
        AlertDialog(
            onDismissRequest = { showPhotoOptions = false },
            title = { Text("Attach receipt") },
            text = { Text("Choose a receipt photo from the system picker or capture one with the camera.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhotoOptions = false
                        val uri = runCatching { viewModel.createCameraImageUri() }.getOrNull()
                        if (uri == null) {
                            Toast.makeText(context, "Could not open the camera.", Toast.LENGTH_SHORT).show()
                        } else {
                            pendingCameraUri = uri
                            takePhotoLauncher.launch(uri)
                        }
                    }
                ) {
                    Text("Camera")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoOptions = false
                        pickPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text("Photo picker")
                }
            }
        )
    }

    // Fullscreen image viewer
    fullscreenImage?.let { image ->
        FullscreenImageViewer(
            image = image,
            onDismiss = { fullscreenImage = null },
            onDeleteRequest = { showPhotoDeleteConfirmation = true }
        )
    }

    // Photo delete confirmation dialog
    if (showPhotoDeleteConfirmation && fullscreenImage != null) {
        AlertDialog(
            onDismissRequest = { showPhotoDeleteConfirmation = false },
            title = { Text("Delete Photo") },
            text = { Text("Are you sure you want to delete this receipt photo? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        fullscreenImage?.let { viewModel.deleteReceiptImage(it) }
                        showPhotoDeleteConfirmation = false
                        fullscreenImage = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Transaction delete confirmation dialog
    if (showTransactionDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showTransactionDeleteConfirmation = false },
            title = { Text("Delete Transaction") },
            text = { Text("Are you sure you want to delete this transaction? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTransactionDeleteConfirmation = false
                        viewModel.deleteTransaction { onNavigateBack() }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTransactionDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { 
                        showTransactionDeleteConfirmation = true
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { paddingValues ->
        if (transactionState == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val transaction = transactionState!!.transaction
            val images = transactionState!!.images
            val displayName = transactionState!!.merchantDisplayName ?: transaction.rawMerchantName ?: "Unknown"

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CurrencyUtil.formatWithCurrency(transaction.amount),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        val dateFormat = SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", LocalLocale.current.platformLocale)
                        Text(
                            text = dateFormat.format(Date(transaction.timestamp)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                // Merchant Card
                OutlinedCard(modifier = Modifier.fillMaxWidth().clickable(
                    onClick = { transaction.merchantId?.let { onNavigateToMerchant(it) } }
                )) {
                    ListItem(
                        headlineContent = { transactionState!!.merchantDisplayName ?.let { Text(it)  } },
                        supportingContent = { Text( transaction.rawMerchantName ?: "Unknown Account") },
                        leadingContent = {
                            Icon(Icons.Default.Store, contentDescription = null)
                        },
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Default.ArrowForwardIos, contentDescription = "Change category", modifier = Modifier.size(20.dp))
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }

                // Account Details Card
                if (!transaction.accountNumber.isNullOrEmpty() || !transactionState!!.accountName.isNullOrEmpty()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(transactionState!!.accountName ?: "Unknown Account") },
                            supportingContent = transaction.accountNumber?.let { { Text(it) } },
                            leadingContent = {
                                Icon(Icons.Default.AccountBalance, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }

                // Category Card
                val categories by viewModel.allCategories.collectAsStateWithLifecycle()
                var showCategoryPicker by remember { mutableStateOf(false) }
                var categorySearchQuery by remember { mutableStateOf("") }

                val filteredCategories = remember(categories, categorySearchQuery) {
                    if (categorySearchQuery.isBlank()) {
                        categories
                    } else {
                        categories.filter { it.name.contains(categorySearchQuery, ignoreCase = true) }
                    }
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showCategoryPicker = true }
                ) {
                    val transactionData = transactionState!!
                    val displayCategory = transactionData.categoryName 
                        ?: transactionData.merchantDefaultCategoryName 
                        ?: "Uncategorized"
                    val categoryColor = transactionData.categoryColor ?: transactionData.merchantDefaultCategoryColor ?: "#9E9E9E"
                    val parsedColor = try {
                        Color(categoryColor.toColorInt())
                    } catch (e: Exception) {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val isSuggested = transactionData.categoryName == null && transactionData.merchantDefaultCategoryName != null

                    ListItem(
                        headlineContent = { Text("Category") },
                        supportingContent = { 
                            Text(if (isSuggested) "$displayCategory (Suggested)" else displayCategory)
                        },
                        leadingContent = {
                            Surface(
                                shape = CircleShape,
                                color = parsedColor.copy(alpha = 0.2f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Category, 
                                        contentDescription = null,
                                        tint = parsedColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            Icon(Icons.Default.Edit, contentDescription = "Change category", modifier = Modifier.size(20.dp))
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )

                    if (showCategoryPicker) {
                        ModalBottomSheet(
                            onDismissRequest = { 
                                showCategoryPicker = false
                                categorySearchQuery = ""
                            },
                            dragHandle = { BottomSheetDefaults.DragHandle() },
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.8f)
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Select Category",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { 
                                        showCategoryPicker = false
                                        onNavigateToCategories() 
                                    }) {
                                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Manage")
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                OutlinedTextField(
                                    value = categorySearchQuery,
                                    onValueChange = { categorySearchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Search categories...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = if (categorySearchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { categorySearchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
                                            }
                                        }
                                    } else null,
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    )
                                )
                                
                                Spacer(modifier = Modifier.height(24.dp))
                                
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 32.dp)
                                ) {
                                    item {
                                        CategoryPickerItem(
                                            name = "None",
                                            isSelected = transaction.categoryId == null,
                                            onClick = {
                                                viewModel.setCategory(null)
                                                showCategoryPicker = false
                                                categorySearchQuery = ""
                                            },
                                            colorHex = "#9E9E9E",
                                            icon = Icons.Default.Close
                                        )
                                    }
                                    
                                    items(filteredCategories) { category ->
                                        CategoryPickerItem(
                                            name = category.name,
                                            isSelected = transaction.categoryId == category.id,
                                            onClick = {
                                                viewModel.setCategory(category.id)
                                                showCategoryPicker = false
                                                categorySearchQuery = ""
                                            },
                                            colorHex = category.colorHex ?: "#9E9E9E"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Split Card
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top =if (splits.isNotEmpty()) 4.dp else 16.dp, bottom = 16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Split", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (splits.isNotEmpty()) {
                                IconButton(onClick = { onNavigateToSplitManagement(transaction.id) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit split", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        if (splits.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onNavigateToSplitManagement(transaction.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Split this expense")
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(splits) { splitWithContact ->
                                    SplitPersonChip(
                                        splitWithContact = splitWithContact,
                                        onTogglePaid = { viewModel.toggleSplitPaidStatus(it) }
                                    )
                                }
                            }
                        }
                    }
                }


                // Location Card
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Location") },
                            leadingContent = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            trailingContent = {
                                IconButton(onClick = { showMapPicker = true }) {
                                    Icon(
                                        if (transaction.latitude != null) Icons.Default.EditLocationAlt else Icons.Default.MyLocation,
                                        contentDescription = "Edit Location"
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        
                        if (transaction.latitude != null && transaction.longitude != null) {
                            val position = GeoPoint(transaction.latitude, transaction.longitude)
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                factory = { ctx ->
                                    Configuration.getInstance().userAgentValue = ctx.packageName
                                    MapView(ctx).apply {
                                        setTileSource(TileSourceFactory.MAPNIK)
                                        setMultiTouchControls(false)
                                        controller.setZoom(15.0)
                                        controller.setCenter(position)
                                        setOnTouchListener { _, _ -> true }

                                        val marker = Marker(this)
                                        marker.position = position
                                        marker.title = displayName
                                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                        overlays.add(marker)
                                    }
                                },
                                update = { mapView ->
                                    mapView.controller.setCenter(position)
                                    mapView.setOnClickListener { showMapPicker = true }
                                }
                            )
                            if (!transaction.locationAddress.isNullOrEmpty()) {
                                Text(
                                    text = transaction.locationAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { showMapPicker = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Location not available", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Fullscreen map picker
                if (showMapPicker) {
                    FullscreenMapPicker(
                        initialLatitude = transaction.latitude,
                        initialLongitude = transaction.longitude,
                        merchantName = displayName,
                        onConfirm = { lat, lng ->
                            viewModel.updateLocation(lat, lng)
                            showMapPicker = false
                        },
                        onDismiss = { showMapPicker = false }
                    )
                }

                // Notes Card
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Notes", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            placeholder = { Text("Add details") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { viewModel.updateNotes(notesText) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Save")
                        }
                    }
                }

                // Receipts Card
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Receipts", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable { showPhotoOptions = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Add, contentDescription = "Add Photo", tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Add Photo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            items(images) { image ->
                                ReceiptImageThumbnail(
                                    imagePath = image.imagePath,
                                    onClick = { fullscreenImage = image }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPersonChip(
    splitWithContact: SplitWithContact,
    onTogglePaid: (TransactionSplitEntity) -> Unit
) {
    val isMe = splitWithContact.split.contactId == TransactionSplitEntity.ME_CONTACT_ID
    val displayName = if (isMe) "Me" else buildString {
        append(splitWithContact.contact?.firstName ?: "?")
        splitWithContact.contact?.lastName?.let { ln ->
            if (ln.isNotBlank()) {
                append(" ")
                append(ln.first())
                append(".")
            }
        }
    }
    val initials = if (isMe) "Me" else buildString {
        append((splitWithContact.contact?.firstName?.firstOrNull() ?: '?').uppercaseChar())
        splitWithContact.contact?.lastName?.firstOrNull()?.let { append(it.uppercaseChar()) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp)
    ) {
        Box {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .size(44.dp)
                    .then(
                        if (!isMe) {
                            Modifier
                                .clip(MaterialTheme.shapes.extraLarge)
                                .clickable { onTogglePaid(splitWithContact.split) }
                        } else {
                            Modifier
                        }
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
            if (isMe || splitWithContact.split.isPaid) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Paid",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.BottomEnd)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = CurrencyUtil.formatWithCurrency(splitWithContact.split.amount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReceiptImageThumbnail(imagePath: String, onClick: () -> Unit) {
    val imageBitmap = remember(imagePath) {
        decodeReceiptThumbnail(imagePath)?.asImageBitmap()
    }

    if (imageBitmap == null) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Missing",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    } else {
        Image(
            bitmap = imageBitmap,
            contentDescription = "Receipt photo",
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun FullscreenImageViewer(
    image: TransactionImageEntity,
    onDismiss: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val fullBitmap = remember(image.imagePath) {
        BitmapFactory.decodeFile(image.imagePath)?.asImageBitmap()
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
        ) {
            if (fullBitmap != null) {
                Image(
                    bitmap = fullBitmap,
                    contentDescription = "Receipt photo fullscreen",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Image could not be loaded",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Close button (top-start)
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .statusBarsPadding()
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }

            // Delete button (bottom-center)
            FilledTonalButton(
                onClick = onDeleteRequest,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(32.dp)
                    .navigationBarsPadding(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Photo")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullscreenMapPicker(
    initialLatitude: Double?,
    initialLongitude: Double?,
    merchantName: String,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasInitial = initialLatitude != null && initialLongitude != null
    val defaultPoint = if (hasInitial) GeoPoint(initialLatitude, initialLongitude) else GeoPoint(20.5937, 78.9629)
    val defaultZoom = if (hasInitial) 15.0 else 5.0

    var selectedLat by remember { mutableStateOf(initialLatitude) }
    var selectedLng by remember { mutableStateOf(initialLongitude) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(if (hasInitial) "Edit Location" else "Set Location")
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                if (selectedLat != null && selectedLng != null) {
                                    onConfirm(selectedLat!!, selectedLng!!)
                                }
                            },
                            enabled = selectedLat != null && selectedLng != null
                        ) {
                            Text("Confirm")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        Configuration.getInstance().userAgentValue = ctx.packageName
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(defaultZoom)
                            controller.setCenter(defaultPoint)

                            // Add initial marker if editing
                            if (hasInitial) {
                                val marker = Marker(this)
                                marker.position = defaultPoint
                                marker.title = merchantName
                                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                overlays.add(marker)
                            }

                            // Tap to place/move marker
                            val mapEventsOverlay = object : Overlay() {
                                override fun onSingleTapConfirmed(
                                    e: MotionEvent?,
                                    mapView: MapView?
                                ): Boolean {
                                    if (e == null || mapView == null) return false
                                    val projection = mapView.projection
                                    val geoPoint = projection.fromPixels(e.x.toInt(), e.y.toInt()) as GeoPoint

                                    selectedLat = geoPoint.latitude
                                    selectedLng = geoPoint.longitude

                                    // Remove old markers and add new one
                                    mapView.overlays.removeAll { it is Marker }
                                    val marker = Marker(mapView)
                                    marker.position = geoPoint
                                    marker.title = merchantName
                                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    mapView.overlays.add(marker)
                                    mapView.invalidate()
                                    return true
                                }
                            }
                            overlays.add(0, mapEventsOverlay)
                        }
                    }
                )

                // Hint text at the bottom
                if (selectedLat == null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.inverseSurface,
                        tonalElevation = 4.dp
                    ) {
                        Text(
                            text = "Tap on the map to set location",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                }
            }
        }
    }
}

private fun decodeReceiptThumbnail(imagePath: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(imagePath, bounds)

    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds, reqWidth = 256, reqHeight = 256)
    }
    return BitmapFactory.decodeFile(imagePath, options)
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    reqWidth: Int,
    reqHeight: Int
): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        var halfHeight = height / 2
        var halfWidth = width / 2

        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }

    return inSampleSize
}

@Composable
private fun CategoryPickerItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    colorHex: String,
    icon: ImageVector? = null
) {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) parsedColor.copy(alpha = 0.15f) else Color.Transparent,
        ),
        border = if (isSelected) BorderStroke(2.dp, parsedColor) else null
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = parsedColor,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text(
                                text = name.firstOrNull()?.uppercase() ?: "?",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isSelected) parsedColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
