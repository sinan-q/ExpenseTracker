package com.sinxn.expensetracker.ui.navigation

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object Permissions : Screen("permissions")
    object TemplateSetup : Screen("template_setup")
    object TemplateBuilder : Screen("template_builder")
    object Sync : Screen("sync")
    object Dashboard : Screen("dashboard")
    object Settings : Screen("settings")
    object TransactionDetail : Screen("transaction_detail/{transactionId}") {
        fun createRoute(transactionId: Long) = "transaction_detail/$transactionId"
    }
}
