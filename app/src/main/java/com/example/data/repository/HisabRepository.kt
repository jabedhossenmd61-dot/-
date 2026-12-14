package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HisabRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : HisabDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        subcollection: String,
        orderField: String = "createdAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .orderBy(orderField, Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeProfile(): Flow<BusinessProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(BusinessProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeProducts(): Flow<List<Product>> = observeSubcollection("products")
    override fun observeCustomers(): Flow<List<Party>> = observeSubcollection("customers")
    override fun observeSuppliers(): Flow<List<Party>> = observeSubcollection("suppliers")
    override fun observeSales(): Flow<List<InvoiceDocument>> = observeSubcollection("sales", "dateMillis")
    override fun observePurchases(): Flow<List<InvoiceDocument>> = observeSubcollection("purchases", "dateMillis")
    override fun observeCashMemos(): Flow<List<InvoiceDocument>> = observeSubcollection("cash_memos", "dateMillis")
    override fun observeReceipts(): Flow<List<Receipt>> = observeSubcollection("receipts", "dateMillis")
    override fun observeLedgerEntries(): Flow<List<LedgerEntry>> = observeSubcollection("ledger_entries", "dateMillis")
    override fun observeNotifications(): Flow<List<AppNotification>> = observeSubcollection("notifications", "dateMillis")

    override suspend fun ensureProfileInitialized(pending: PendingRegistrationData?): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val docRef = userDoc(uid)
        return try {
            val existing = docRef.get().await()
            val resolvedOwner = pending?.ownerName?.takeIf { it.isNotBlank() }
                ?: user.displayName
                ?: "ব্যবসায়ী"
            val resolvedBusiness = pending?.businessName?.takeIf { it.isNotBlank() }
                ?: pending?.ownerName?.takeIf { it.isNotBlank() }?.let { "$it এন্টারপ্রাইজ" }
                ?: user.displayName?.let { "$it এন্টারপ্রাইজ" }
                ?: "ব্যবসা হিসাব স্টোর"
            val resolvedPhone = pending?.phone?.takeIf { it.isNotBlank() } ?: (user.phoneNumber ?: "")
            val resolvedAddress = pending?.address?.takeIf { it.isNotBlank() } ?: "ঢাকা, বাংলাদেশ"
            val resolvedLogo = pending?.logoUri?.takeIf { it.isNotBlank() } ?: (user.photoUrl?.toString() ?: "")

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "businessName" to resolvedBusiness.take(120),
                    "ownerName" to resolvedOwner.take(120),
                    "phone" to resolvedPhone.take(40),
                    "email" to (user.email ?: "").take(120),
                    "address" to resolvedAddress.take(300),
                    "businessType" to "খুচরা ও পাইকারি",
                    "currency" to "BDT (৳)",
                    "language" to "bn",
                    "darkMode" to false,
                    "pinEnabled" to false,
                    "pinCode" to "",
                    "subscriptionTier" to "FREE",
                    "logoUri" to resolvedLogo.take(500),
                    "categories" to listOf("মুদি", "ইলেকট্রনিক্স", "পোশাক", "পানীয়", "স্টেশনারি", "অন্যান্য"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (pending != null) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pending.ownerName.isNotBlank()) updates["ownerName"] = pending.ownerName.take(120)
                if (pending.businessName.isNotBlank()) updates["businessName"] = pending.businessName.take(120)
                if (pending.phone.isNotBlank()) updates["phone"] = pending.phone.take(40)
                if (pending.address.isNotBlank()) updates["address"] = pending.address.take(300)
                if (pending.logoUri.isNotBlank()) updates["logoUri"] = pending.logoUri.take(500)
                if (updates.size > 1) {
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(profile: BusinessProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = userDoc(uid)
        return try {
            require(profile.businessName.isNotBlank()) { "Business name is required" }
            require(profile.ownerName.isNotBlank()) { "Owner name is required" }
            val payload = mapOf(
                "businessName" to profile.businessName.trim().take(120),
                "ownerName" to profile.ownerName.trim().take(120),
                "phone" to profile.phone.trim().take(40),
                "email" to profile.email.trim().take(120),
                "address" to profile.address.trim().take(300),
                "businessType" to profile.businessType.trim().take(80),
                "currency" to profile.currency.trim().take(20),
                "language" to if (profile.language in listOf("bn", "en")) profile.language else "bn",
                "darkMode" to profile.darkMode,
                "pinEnabled" to profile.pinEnabled,
                "pinCode" to profile.pinCode.take(16),
                "subscriptionTier" to if (profile.subscriptionTier in listOf("FREE", "BASIC", "PROFESSIONAL", "UNLIMITED")) profile.subscriptionTier else "FREE",
                "logoUri" to profile.logoUri.take(500),
                "categories" to profile.categories.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveProduct(product: Product): Result<Unit> {
        val uid = requireUserId()
        val col = userDoc(uid).collection("products")
        val isCreate = product.id.isBlank()
        val docRef = if (isCreate) col.document() else col.document(product.id)
        return try {
            require(product.name.isNotBlank()) { "পণ্যের নাম আবশ্যক" }
            require(product.code.isNotBlank()) { "পণ্যের কোড আবশ্যক" }
            require(product.sellingPrice >= 0.0) { "বিক্রয় মূল্য ০ বা তার বেশি হতে হবে" }
            require(product.stockQuantity >= 0L) { "স্টক পরিমাণ ০ বা তার বেশি হতে হবে" }

            val base = mutableMapOf<String, Any>(
                "name" to product.name.trim().take(160),
                "code" to product.code.trim().take(64),
                "category" to product.category.ifBlank { "অন্যান্য" }.take(80),
                "purchasePrice" to product.purchasePrice.coerceAtLeast(0.0),
                "sellingPrice" to product.sellingPrice.coerceAtLeast(0.0),
                "stockQuantity" to product.stockQuantity.coerceAtLeast(0L),
                "lowStockThreshold" to product.lowStockThreshold.coerceAtLeast(0L),
                "unit" to product.unit.ifBlank { "পিস" }.take(40),
                "description" to product.description.take(1000),
                "imageUri" to product.imageUri.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(productId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("products").document(productId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveParty(isCustomer: Boolean, party: Party): Result<String> {
        val uid = requireUserId()
        val colName = if (isCustomer) "customers" else "suppliers"
        val col = userDoc(uid).collection(colName)
        val isCreate = party.id.isBlank()
        val docRef = if (isCreate) col.document() else col.document(party.id)
        return try {
            require(party.name.isNotBlank()) { "নাম আবশ্যক" }
            val payload = mutableMapOf<String, Any>(
                "name" to party.name.trim().take(120),
                "phone" to party.phone.trim().take(40),
                "address" to party.address.trim().take(300),
                "totalAmount" to party.totalAmount.coerceAtLeast(0.0),
                "paidAmount" to party.paidAmount.coerceAtLeast(0.0),
                "notes" to party.notes.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteParty(isCustomer: Boolean, partyId: String): Result<Unit> {
        val uid = requireUserId()
        val colName = if (isCustomer) "customers" else "suppliers"
        val docRef = userDoc(uid).collection(colName).document(partyId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveSale(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentCustomers: List<Party>
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("sales").document()
        return try {
            require(invoice.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            // Validate stock availability before write
            for (line in invoice.items) {
                val prod = currentProducts.firstOrNull { it.id == line.productId }
                if (prod != null && line.quantity > prod.stockQuantity) {
                    throw IllegalArgumentException("${prod.name} এর পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stockQuantity})")
                }
            }

            val batch = db.batch()
            val payload = invoiceToMap(invoice)
            batch.set(docRef, payload)

            // Decrement stock & trigger low-stock notification if needed
            for (line in invoice.items) {
                val prod = currentProducts.firstOrNull { it.id == line.productId } ?: continue
                val newQty = (prod.stockQuantity - line.quantity).coerceAtLeast(0L)
                val prodRef = userDoc(uid).collection("products").document(prod.id)
                batch.update(prodRef, mapOf("stockQuantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()))
                if (newQty <= prod.lowStockThreshold) {
                    val notifRef = userDoc(uid).collection("notifications").document()
                    batch.set(notifRef, notificationMap(
                        category = "SYSTEM",
                        title = if (newQty == 0L) "স্টক শেষ: ${prod.name}" else "কম স্টক সতর্কতা: ${prod.name}",
                        message = "বর্তমান স্টক: $newQty ${prod.unit}"
                    ))
                }
            }

            // Update customer balance if selected
            if (invoice.partyId.isNotBlank()) {
                val cust = currentCustomers.firstOrNull { it.id == invoice.partyId }
                if (cust != null) {
                    val custRef = userDoc(uid).collection("customers").document(cust.id)
                    batch.update(custRef, mapOf(
                        "totalAmount" to (cust.totalAmount + invoice.grandTotal),
                        "paidAmount" to (cust.paidAmount + invoice.paidAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
            }

            // Event notification
            val saleNotifRef = userDoc(uid).collection("notifications").document()
            batch.set(saleNotifRef, notificationMap(
                category = "TRANSACTIONS",
                title = "নতুন বিক্রয়: ${invoice.invoiceNumber}",
                message = "${invoice.partyName} — ৳${invoice.grandTotal.toLong()}"
            ))

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun savePurchase(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentSuppliers: List<Party>
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("purchases").document()
        return try {
            require(invoice.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            val batch = db.batch()
            batch.set(docRef, invoiceToMap(invoice))

            for (line in invoice.items) {
                val prod = currentProducts.firstOrNull { it.id == line.productId } ?: continue
                val newQty = prod.stockQuantity + line.quantity
                val prodRef = userDoc(uid).collection("products").document(prod.id)
                batch.update(prodRef, mapOf(
                    "stockQuantity" to newQty,
                    "purchasePrice" to line.unitPrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            if (invoice.partyId.isNotBlank()) {
                val sup = currentSuppliers.firstOrNull { it.id == invoice.partyId }
                if (sup != null) {
                    val supRef = userDoc(uid).collection("suppliers").document(sup.id)
                    batch.update(supRef, mapOf(
                        "totalAmount" to (sup.totalAmount + invoice.grandTotal),
                        "paidAmount" to (sup.paidAmount + invoice.paidAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
            }

            val notifRef = userDoc(uid).collection("notifications").document()
            batch.set(notifRef, notificationMap(
                category = "TRANSACTIONS",
                title = "নতুন ক্রয়: ${invoice.invoiceNumber}",
                message = "${invoice.partyName} — ৳${invoice.grandTotal.toLong()}"
            ))

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveCashMemo(
        memo: InvoiceDocument,
        currentProducts: List<Product>
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("cash_memos").document()
        return try {
            require(memo.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            for (line in memo.items) {
                val prod = currentProducts.firstOrNull { it.id == line.productId }
                if (prod != null && line.quantity > prod.stockQuantity) {
                    throw IllegalArgumentException("${prod.name} এর পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stockQuantity})")
                }
            }
            val batch = db.batch()
            batch.set(docRef, invoiceToMap(memo))
            for (line in memo.items) {
                val prod = currentProducts.firstOrNull { it.id == line.productId } ?: continue
                val newQty = (prod.stockQuantity - line.quantity).coerceAtLeast(0L)
                batch.update(
                    userDoc(uid).collection("products").document(prod.id),
                    mapOf("stockQuantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            val notifRef = userDoc(uid).collection("notifications").document()
            batch.set(notifRef, notificationMap(
                category = "TRANSACTIONS",
                title = "ক্যাশ মেমো: ${memo.invoiceNumber}",
                message = "${memo.partyName} — ৳${memo.grandTotal.toLong()}"
            ))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveReceipt(receipt: Receipt, currentCustomers: List<Party>): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("receipts").document()
        return try {
            require(receipt.amount > 0.0) { "রসিদের পরিমাণ ০ এর বেশি হতে হবে" }
            val batch = db.batch()
            batch.set(docRef, mapOf(
                "receiptNumber" to receipt.receiptNumber.take(64),
                "customerId" to receipt.customerId.take(128),
                "customerName" to receipt.customerName.trim().take(160),
                "amount" to receipt.amount,
                "paymentMethod" to receipt.paymentMethod.take(60),
                "paymentStatus" to receipt.paymentStatus,
                "notes" to receipt.notes.take(500),
                "dateMillis" to receipt.dateMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            if (receipt.customerId.isNotBlank()) {
                val cust = currentCustomers.firstOrNull { it.id == receipt.customerId }
                if (cust != null) {
                    batch.update(
                        userDoc(uid).collection("customers").document(cust.id),
                        mapOf(
                            "paidAmount" to (cust.paidAmount + receipt.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val ledgerRef = userDoc(uid).collection("ledger_entries").document()
            batch.set(ledgerRef, mapOf(
                "entryType" to "PAYMENT_IN",
                "accountName" to "বকেয়া আদায় (${receipt.receiptNumber})",
                "partyId" to receipt.customerId.take(128),
                "partyName" to receipt.customerName.trim().take(160),
                "description" to receipt.notes.take(500),
                "amount" to receipt.amount,
                "paymentMethod" to receipt.paymentMethod.take(60),
                "paymentStatus" to receipt.paymentStatus,
                "dateMillis" to receipt.dateMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val notifRef = userDoc(uid).collection("notifications").document()
            batch.set(notifRef, notificationMap(
                category = "TRANSACTIONS",
                title = "রসিদ সংরক্ষিত: ${receipt.receiptNumber}",
                message = "${receipt.customerName} — ৳${receipt.amount.toLong()}"
            ))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveLedgerEntry(entry: LedgerEntry): Result<Unit> {
        val uid = requireUserId()
        val col = userDoc(uid).collection("ledger_entries")
        val isCreate = entry.id.isBlank()
        val docRef = if (isCreate) col.document() else col.document(entry.id)
        return try {
            require(entry.accountName.isNotBlank()) { "হিসাবের নাম আবশ্যক" }
            require(entry.partyName.isNotBlank()) { "পক্ষের নাম আবশ্যক" }
            val payload = mutableMapOf<String, Any>(
                "entryType" to entry.entryType,
                "accountName" to entry.accountName.trim().take(120),
                "partyId" to entry.partyId.take(128),
                "partyName" to entry.partyName.trim().take(160),
                "description" to entry.description.take(500),
                "amount" to entry.amount.coerceAtLeast(0.0),
                "paymentMethod" to entry.paymentMethod.take(60),
                "paymentStatus" to entry.paymentStatus,
                "dateMillis" to entry.dateMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteLedgerEntry(entryId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("ledger_entries").document(entryId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("notifications").document(notificationId)
        return try {
            docRef.update(mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        val uid = requireUserId()
        return try {
            val unread = notifications.filter { !it.read }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.forEach { n ->
                val ref = userDoc(uid).collection("notifications").document(n.id)
                batch.update(ref, mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    override suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("notifications").document(notificationId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun resetAllData(): Result<Unit> {
        val uid = requireUserId()
        val subcollections = listOf(
            "products", "customers", "suppliers", "sales",
            "purchases", "cash_memos", "receipts", "ledger_entries", "notifications"
        )
        return try {
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun invoiceToMap(doc: InvoiceDocument): Map<String, Any> = mapOf(
        "invoiceNumber" to doc.invoiceNumber.take(64),
        "partyId" to doc.partyId.take(128),
        "partyName" to doc.partyName.trim().take(160),
        "items" to doc.items.take(50).map { line ->
            mapOf(
                "productId" to line.productId,
                "productName" to line.productName,
                "quantity" to line.quantity,
                "unitPrice" to line.unitPrice,
                "costPrice" to line.costPrice,
                "lineTotal" to line.lineTotal
            )
        },
        "totalQuantity" to doc.totalQuantity,
        "subtotal" to doc.subtotal,
        "discount" to doc.discount,
        "tax" to doc.tax,
        "grandTotal" to doc.grandTotal,
        "paidAmount" to doc.paidAmount,
        "dueAmount" to doc.dueAmount,
        "totalCost" to doc.totalCost,
        "paymentMethod" to doc.paymentMethod.take(60),
        "paymentStatus" to doc.paymentStatus,
        "notes" to doc.notes.take(500),
        "dateMillis" to doc.dateMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun notificationMap(category: String, title: String, message: String): Map<String, Any> = mapOf(
        "category" to category,
        "title" to title.take(160),
        "message" to message.take(500),
        "read" to false,
        "dateMillis" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
