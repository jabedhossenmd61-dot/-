package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class BusinessProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val businessName: String = "আমার ব্যবসা",
    val ownerName: String = "ব্যবসায়ী",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val businessType: String = "খুচরা ও পাইকারি",
    val currency: String = "BDT (৳)",
    val language: String = "bn",
    val darkMode: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val subscriptionTier: String = "FREE",
    val logoUri: String = "",
    val categories: List<String> = listOf("মুদি", "ইলেকট্রনিক্স", "পোশাক", "পানীয়", "স্টেশনারি", "অন্যান্য"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val category: String = "অন্যান্য",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val stockQuantity: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val unit: String = "পিস",
    val description: String = "",
    val imageUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val dueAmount: Double get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class InvoiceLineItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 0L,
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class InvoiceDocument(
    @DocumentId val id: String = "",
    val invoiceNumber: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val items: List<InvoiceLineItem> = emptyList(),
    val totalQuantity: Long = 0L,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val totalCost: Double = 0.0,
    val paymentMethod: String = "Cash",
    val paymentStatus: String = "PAID",
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Receipt(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = "Cash",
    val paymentStatus: String = "PAID",
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val entryType: String = "EXPENSE",
    val accountName: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val description: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = "Cash",
    val paymentStatus: String = "PAID",
    val dateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val category: String = "TRANSACTIONS",
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val dateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AccountingSummary(
    val todaySales: Double = 0.0,
    val todayPurchase: Double = 0.0,
    val todayProfit: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalPurchase: Double = 0.0,
    val totalCogs: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalOtherIncome: Double = 0.0,
    val netProfit: Double = 0.0,
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val totalStockValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0
)

enum class DateFilter(val bn: String, val en: String) {
    ALL("সকল", "All"),
    TODAY("আজ", "Today"),
    WEEK("এই সপ্তাহ", "This Week"),
    MONTH("এই মাস", "This Month"),
    CUSTOM("নির্দিষ্ট তারিখ", "Custom Date")
}

data class RecentTransactionUi(
    val id: String,
    val type: String,
    val title: String,
    val partyName: String,
    val dateMillis: Long,
    val amount: Double,
    val status: String,
    val isPositive: Boolean
)
