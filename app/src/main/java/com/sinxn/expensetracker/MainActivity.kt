package com.sinxn.expensetracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.sinxn.expensetracker.core.util.NotificationHelper
import com.sinxn.expensetracker.ui.navigation.ExpenseTrackerNavHost
import com.sinxn.expensetracker.ui.navigation.Screen
import com.sinxn.expensetracker.ui.theme.ExpenseTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var pendingTransactionNavigationId by mutableLongStateOf(NO_TRANSACTION_ID)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExpenseTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    // Check if core permissions are granted
                    val hasSmsPermission = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECEIVE_SMS
                    ) == PackageManager.PERMISSION_GRANTED

                    // Handle cold start intent
                    val initialTransactionId = intent.getTransactionIdExtra()
                    val startDestination = if (initialTransactionId != NO_TRANSACTION_ID) {
                        Screen.TransactionDetail.createRoute(initialTransactionId, fromNotification = true)
                    } else if (!hasSmsPermission) {
                        Screen.Welcome.route
                    } else {
                        Screen.Dashboard.route
                    }

                    ExpenseTrackerNavHost(
                        navController = navController,
                        startDestination = startDestination
                    )

                    LaunchedEffect(pendingTransactionNavigationId) {
                        val transactionId = pendingTransactionNavigationId
                        if (transactionId != NO_TRANSACTION_ID) {
                            navController.navigate(Screen.TransactionDetail.createRoute(transactionId, fromNotification = true)) {
                                launchSingleTop = true
                            }
                            pendingTransactionNavigationId = NO_TRANSACTION_ID
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTransactionNavigationId = intent.getTransactionIdExtra()
    }

    private fun Intent?.getTransactionIdExtra(): Long {
        return this?.getLongExtra(NotificationHelper.EXTRA_TRANSACTION_ID, NO_TRANSACTION_ID)
            ?: NO_TRANSACTION_ID
    }

    private companion object {
        const val NO_TRANSACTION_ID = -1L
    }
}
