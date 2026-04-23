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
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.sinxn.expensetracker.ui.navigation.ExpenseTrackerNavHost
import com.sinxn.expensetracker.ui.navigation.Screen
import com.sinxn.expensetracker.ui.theme.ExpenseTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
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
                    val initialTransactionId = intent?.getLongExtra("transactionId", -1L) ?: -1L
                    val startDestination = if (initialTransactionId != -1L) {
                        Screen.TransactionDetail.createRoute(initialTransactionId)
                    } else if (!hasSmsPermission) {
                        Screen.Welcome.route
                    } else {
                        Screen.Dashboard.route
                    }

                    ExpenseTrackerNavHost(
                        navController = navController,
                        startDestination = startDestination
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Handle when the activity is already running but receives a new intent
        val transactionId = intent.getLongExtra("transactionId", -1L)
        // Note: For a robust implementation, we might need to expose the NavController
        // or use a shared ViewModel to handle navigation events from outside the composable.
        // For simplicity in this structure, if the app is already open and a new intent comes,
        // it might be better handled via a SideEffect in a composable reacting to intent changes.
        // A common pattern is to update a MutableState in the activity and pass it down.
        // We will keep it simple for now, cold start is handled in onCreate.
    }
}