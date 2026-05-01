package com.sinxn.expensetracker.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionsScreen(
    onPermissionsGrantedOrSkipped: () -> Unit
) {
    val context = LocalContext.current

    // SMS Permissions
    val smsPermissionsState = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
    )

    // Location Permissions (Foreground)
    val locationForegroundState = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    )

    // Location Permissions (Background) - Needed for background SMS processing
    val locationBackgroundState = rememberPermissionState(
        Manifest.permission.ACCESS_BACKGROUND_LOCATION
    )

    // Notification Permission (Android 13+)
    val notificationsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    val isSmsGranted = smsPermissionsState.allPermissionsGranted
    val isLocationForegroundGranted = locationForegroundState.allPermissionsGranted
    val isLocationBackgroundGranted = locationBackgroundState.status.isGranted
    val isNotificationsGranted = notificationsState?.status?.isGranted ?: true

    // Check if everything we absolutely need is granted
    val isAllGranted = isSmsGranted && isLocationForegroundGranted && isLocationBackgroundGranted && isNotificationsGranted

    LaunchedEffect(isAllGranted) {
        if (isAllGranted) {
            onPermissionsGrantedOrSkipped()
        }
    }

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (isAllGranted) {
                    Button(
                        onClick = onPermissionsGrantedOrSkipped,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text("Continue", style = MaterialTheme.typography.titleMedium)
                    }
                }
                // Hide the skip for now button for now
//                else {
//                    TextButton(
//                        onClick = onPermissionsGrantedOrSkipped,
//                        modifier = Modifier.fillMaxWidth()
//                    ) {
//                        Text("Skip for now (Features will be limited)")
//                    }
//                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "App Permissions",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "To work automatically, the app needs the following access.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                )
            }

            // SMS Permission Card
            item {
                var showSmsGuide by remember { mutableStateOf(false) }

                PermissionCard(
                    title = "SMS Messages",
                    description = "Required to automatically detect and parse incoming bank transactions as they happen.",
                    icon = Icons.Default.Email,
                    isGranted = isSmsGranted,
                    actionContent = {
                        if (!isSmsGranted) {
                            Column {
                                Button(onClick = { smsPermissionsState.launchMultiplePermissionRequest() }) {
                                    Text("Grant SMS Access")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(onClick = { showSmsGuide = !showSmsGuide }) {
                                    Text("Not working? Tap for Help")
                                }
                                
                                AnimatedVisibility(visible = showSmsGuide) {
                                    RestrictedSettingsGuide(context)
                                }
                            }
                        }
                    }
                )
            }

            // Location Permission Card
            item {
                PermissionCard(
                    title = "Location",
                    description = "Used to automatically tag expenses with the place they occurred when a transaction happens.",
                    icon = Icons.Default.LocationOn,
                    isGranted = isLocationForegroundGranted && isLocationBackgroundGranted,
                    actionContent = {
                        if (!isLocationForegroundGranted) {
                            Button(onClick = { locationForegroundState.launchMultiplePermissionRequest() }) {
                                Text("Grant Location")
                            }
                        } else if (!isLocationBackgroundGranted) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Warning",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Background Access Needed",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "To tag transactions that arrive via SMS when the app is closed, you must select \"Allow all the time\" in App Settings.\n\n" +
                                            "1. Open App Settings (button below).\n" +
                                            "2. Tap Permissions -> Location.\n" +
                                            "3. Select \"Allow all the time\" ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { openAppSettings(context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("Open App Settings")
                                }
                            }
                        }
                    }
                )
            }

            // Notification Permission Card
            if (notificationsState != null) {
                item {
                    PermissionCard(
                        title = "Notifications",
                        description = "Alerts you when a new expense is successfully recorded automatically.",
                        icon = Icons.Default.Notifications,
                        isGranted = isNotificationsGranted,
                        actionContent = {
                            if (!isNotificationsGranted) {
                                Button(onClick = { notificationsState.launchPermissionRequest() }) {
                                    Text("Grant Notifications")
                                }
                            }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun PermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    actionContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isGranted) {
                        Text(
                            text = "Granted",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (isGranted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Granted",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isGranted) {
                Spacer(modifier = Modifier.height(16.dp))
                actionContent()
            }
        }
    }
}

@Composable
fun RestrictedSettingsGuide(context: Context) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(12.dp)
    ) {
        Text(
            text = "Android 13+ \"Restricted Setting\" Fix",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Since Android 13, Android blocks SMS permission, you have to manually grant it. To fix:\n\n" +
                    "1. Open App Settings (button below).\n" +
                    "2. Tap the 3 dots (⋮) in the top right corner.\n" +
                    "3. Tap 'Allow restricted settings'.\n" +
                    "4. Come back here and tap 'Grant SMS Access' again.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = { openAppSettings(context) }) {
            Text("Open App Settings")
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}
