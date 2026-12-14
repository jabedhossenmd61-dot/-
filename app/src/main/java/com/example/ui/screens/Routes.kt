package com.example.ui.screens

object Routes {
    const val HOME = "home"
    const val SALES = "sales"
    const val PURCHASE = "purchase"
    const val CASH_MEMO = "cash_memo"
    const val RECEIPT = "receipt"
    const val LEDGER = "ledger"
    const val REPORTS = "reports"
    const val STOCK = "stock"
    const val ADD_PRODUCT = "add_product"
    const val EDIT_PRODUCT = "edit_product/{productId}"
    const val PARTIES = "parties"
    const val AI_STUDIO = "ai_studio"
    const val SETTINGS = "settings"
    const val ACCOUNT = "account"
    const val NOTIFICATIONS = "notifications"
    const val PREMIUM = "premium"
    const val HELP = "help"
    const val ABOUT = "about"

    fun editProduct(productId: String) = "edit_product/$productId"
}
