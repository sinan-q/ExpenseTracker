package com.sinxn.expensetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.sinxn.expensetracker.feature.dashboard.DashboardScreen
import com.sinxn.expensetracker.feature.onboarding.PermissionsScreen
import com.sinxn.expensetracker.feature.onboarding.SyncScreen
import com.sinxn.expensetracker.feature.onboarding.TemplateSetupScreen
import com.sinxn.expensetracker.feature.onboarding.WelcomeScreen
import com.sinxn.expensetracker.feature.settings.SettingsScreen
import com.sinxn.expensetracker.feature.splitmanagement.SplitManagementScreen
import com.sinxn.expensetracker.feature.templatebuilder.TemplateBuilderScreen
import com.sinxn.expensetracker.feature.transactiondetail.TransactionDetailScreen

@Composable
fun ExpenseTrackerNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Dashboard.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(route = Screen.Welcome.route) {
            WelcomeScreen(
                onNavigateNext = {
                    navController.navigate(Screen.Permissions.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.Permissions.route) {
            PermissionsScreen(
                onPermissionsGrantedOrSkipped = {
                    navController.navigate(Screen.TemplateSetup.route)
                }
            )
        }

        composable(route = Screen.TemplateSetup.route) {
            TemplateSetupScreen(
                onNavigateNext = {
                    navController.navigate(Screen.Sync.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToTemplateBuilder = {
                    navController.navigate(Screen.TemplateBuilder.createRoute())
                },
                onNavigateToEditTemplate = { templateId ->
                    navController.navigate(Screen.TemplateBuilder.createRoute(templateId))
                }
            )
        }

        composable(
            route = Screen.TemplateBuilder.route,
            arguments = listOf(
                navArgument("templateId") { type = NavType.LongType; defaultValue = -1L }
            )
        ) {
            TemplateBuilderScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = Screen.Sync.route) {
            SyncScreen(
                onNavigateToDashboard = {
                    val previousRoute = navController.previousBackStackEntry?.destination?.route
                    if (previousRoute == Screen.Settings.route) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Sync.route) { inclusive = true }
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToTransactionDetail = { transactionId ->
                    navController.navigate(Screen.TransactionDetail.createRoute(transactionId))
                }
            )
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSync = {
                    navController.navigate(Screen.Sync.route)
                },
                onNavigateToTemplateBuilder = {
                    navController.navigate(Screen.TemplateBuilder.createRoute())
                },
                onNavigateToEditTemplate = { templateId ->
                    navController.navigate(Screen.TemplateBuilder.createRoute(templateId))
                }
            )
        }

        composable(
            route = Screen.TransactionDetail.route,
            arguments = listOf(
                navArgument("transactionId") { type = NavType.LongType },
                navArgument("fromNotification") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getLong("transactionId") ?: -1L
            TransactionDetailScreen(
                transactionId = transactionId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSplitManagement = { txnId ->
                    navController.navigate(Screen.SplitManagement.createRoute(txnId))
                }
            )
        }

        composable(
            route = Screen.SplitManagement.route,
            arguments = listOf(
                navArgument("transactionId") { type = NavType.LongType }
            )
        ) {
            SplitManagementScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
