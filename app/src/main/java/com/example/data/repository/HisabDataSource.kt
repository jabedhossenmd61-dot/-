package com.example.data.repository

import com.example.data.model.AppNotification
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import kotlinx.coroutines.flow.Flow

interface HisabDataSource {
    fun observeProfile(): Flow<BusinessProfile?>
    fun observeProducts(): Flow<List<Product>>
    fun observeCustomers(): Flow<List<Party>>
    fun observeSuppliers(): Flow<List<Party>>
    fun observeSales(): Flow<List<InvoiceDocument>>
    fun observePurchases(): Flow<List<InvoiceDocument>>
    fun observeCashMemos(): Flow<List<InvoiceDocument>>
    fun observeReceipts(): Flow<List<Receipt>>
    fun observeLedgerEntries(): Flow<List<LedgerEntry>>
    fun observeNotifications(): Flow<List<AppNotification>>

    suspend fun ensureProfileInitialized(pending: PendingRegistrationData? = null): Result<Unit>
    suspend fun updateProfile(profile: BusinessProfile): Result<Unit>
    suspend fun saveProduct(product: Product): Result<Unit>
    suspend fun deleteProduct(productId: String): Result<Unit>
    suspend fun saveParty(isCustomer: Boolean, party: Party): Result<String>
    suspend fun deleteParty(isCustomer: Boolean, partyId: String): Result<Unit>
    suspend fun saveSale(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentCustomers: List<Party>
    ): Result<Unit>
    suspend fun savePurchase(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentSuppliers: List<Party>
    ): Result<Unit>
    suspend fun saveCashMemo(
        memo: InvoiceDocument,
        currentProducts: List<Product>
    ): Result<Unit>
    suspend fun saveReceipt(receipt: Receipt, currentCustomers: List<Party>): Result<Unit>
    suspend fun saveLedgerEntry(entry: LedgerEntry): Result<Unit>
    suspend fun deleteLedgerEntry(entryId: String): Result<Unit>
    suspend fun markNotificationRead(notificationId: String): Result<Unit>
    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit>
    suspend fun deleteNotification(notificationId: String): Result<Unit>
    suspend fun resetAllData(): Result<Unit>
}
