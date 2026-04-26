package com.sinxn.expensetracker.ui.navigation

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object Permissions : Screen("permissions")
    object TemplateSetup : Screen("template_setup")
    object TemplateBuilder : Screen("template_builder?templateId={templateId}") {
        fun createRoute(templateId: Long? = null): String {
            return if (templateId != null) "template_builder?templateId=$templateId"
            else "template_builder"
        }
    }
    object Sync : Screen("sync")
    object Dashboard : Screen("dashboard")
    object Settings : Screen("settings")
    object TransactionDetail : Screen("transaction_detail/{transactionId}?fromNotification={fromNotification}") {
        fun createRoute(transactionId: Long, fromNotification: Boolean = false) = "transaction_detail/$transactionId?fromNotification=$fromNotification"
    }
    object SplitManagement : Screen("split_management/{transactionId}") {
        fun createRoute(transactionId: Long) = "split_management/$transactionId"
    }
    object CategoryList : Screen("category_list")
    object MerchantList : Screen("merchant_list")
    object MerchantDetail : Screen("merchant_detail/{merchantId}") {
        fun createRoute(merchantId: Long) = "merchant_detail/$merchantId"
    }
}
