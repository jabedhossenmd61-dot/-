package com.example.data.repository

import android.content.Context
import com.example.data.model.AppNotification
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.InvoiceLineItem
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class LocalHisabRepository(context: Context) : HisabDataSource {

    private val storeFile = File(context.applicationContext.filesDir, "hisab_local_store.json")
    private val mutex = Mutex()

    private val _profile = MutableStateFlow<BusinessProfile?>(null)
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    private val _customers = MutableStateFlow<List<Party>>(emptyList())
    private val _suppliers = MutableStateFlow<List<Party>>(emptyList())
    private val _sales = MutableStateFlow<List<InvoiceDocument>>(emptyList())
    private val _purchases = MutableStateFlow<List<InvoiceDocument>>(emptyList())
    private val _cashMemos = MutableStateFlow<List<InvoiceDocument>>(emptyList())
    private val _receipts = MutableStateFlow<List<Receipt>>(emptyList())
    private val _ledger = MutableStateFlow<List<LedgerEntry>>(emptyList())
    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())

    init {
        loadFromDiskSync()
    }

    override fun observeProfile(): Flow<BusinessProfile?> = _profile.asStateFlow()
    override fun observeProducts(): Flow<List<Product>> = _products.asStateFlow()
    override fun observeCustomers(): Flow<List<Party>> = _customers.asStateFlow()
    override fun observeSuppliers(): Flow<List<Party>> = _suppliers.asStateFlow()
    override fun observeSales(): Flow<List<InvoiceDocument>> = _sales.asStateFlow()
    override fun observePurchases(): Flow<List<InvoiceDocument>> = _purchases.asStateFlow()
    override fun observeCashMemos(): Flow<List<InvoiceDocument>> = _cashMemos.asStateFlow()
    override fun observeReceipts(): Flow<List<Receipt>> = _receipts.asStateFlow()
    override fun observeLedgerEntries(): Flow<List<LedgerEntry>> = _ledger.asStateFlow()
    override fun observeNotifications(): Flow<List<AppNotification>> = _notifications.asStateFlow()

    override suspend fun ensureProfileInitialized(pending: PendingRegistrationData?): Result<Unit> =
        mutex.withLock {
            runCatching {
                val existing = _profile.value
                val resolvedOwner = pending?.ownerName?.takeIf { it.isNotBlank() }
                    ?: existing?.ownerName?.takeIf { it.isNotBlank() }
                    ?: "ব্যবসায়ী"
                val resolvedBusiness = pending?.businessName?.takeIf { it.isNotBlank() }
                    ?: pending?.ownerName?.takeIf { it.isNotBlank() }?.let { "$it এন্টারপ্রাইজ" }
                    ?: existing?.businessName?.takeIf { it.isNotBlank() }
                    ?: "ব্যবসা হিসাব স্টোর"
                val resolvedPhone = pending?.phone?.takeIf { it.isNotBlank() }
                    ?: existing?.phone.orEmpty()
                val resolvedAddress = pending?.address?.takeIf { it.isNotBlank() }
                    ?: existing?.address?.takeIf { it.isNotBlank() }
                    ?: "ঢাকা, বাংলাদেশ"
                val resolvedLogo = pending?.logoUri?.takeIf { it.isNotBlank() }
                    ?: existing?.logoUri.orEmpty()

                val updated = (existing ?: BusinessProfile(id = "local_user", userId = "local_user")).copy(
                    businessName = resolvedBusiness.take(120),
                    ownerName = resolvedOwner.take(120),
                    phone = resolvedPhone.take(40),
                    address = resolvedAddress.take(300),
                    logoUri = resolvedLogo.take(500)
                )
                _profile.value = updated
                saveToDisk()
            }
        }

    override suspend fun updateProfile(profile: BusinessProfile): Result<Unit> = mutex.withLock {
        runCatching {
            require(profile.businessName.isNotBlank()) { "Business name is required" }
            require(profile.ownerName.isNotBlank()) { "Owner name is required" }
            _profile.value = profile.copy(id = "local_user", userId = "local_user")
            saveToDisk()
        }
    }

    override suspend fun saveProduct(product: Product): Result<Unit> = mutex.withLock {
        runCatching {
            require(product.name.isNotBlank()) { "পণ্যের নাম আবশ্যক" }
            require(product.code.isNotBlank()) { "পণ্যের কোড আবশ্যক" }
            require(product.sellingPrice >= 0.0) { "বিক্রয় মূল্য ০ বা তার বেশি হতে হবে" }
            require(product.stockQuantity >= 0L) { "স্টক পরিমাণ ০ বা তার বেশি হতে হবে" }

            val id = product.id.ifBlank { newId() }
            val normalized = product.copy(id = id, name = product.name.trim(), code = product.code.trim())
            val list = _products.value.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = normalized else list.add(0, normalized)
            _products.value = list
            saveToDisk()
        }
    }

    override suspend fun deleteProduct(productId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _products.value = _products.value.filterNot { it.id == productId }
            saveToDisk()
        }
    }

    override suspend fun saveParty(isCustomer: Boolean, party: Party): Result<String> = mutex.withLock {
        runCatching {
            require(party.name.isNotBlank()) { "নাম আবশ্যক" }
            val id = party.id.ifBlank { newId() }
            val normalized = party.copy(id = id, name = party.name.trim())
            val target = if (isCustomer) _customers else _suppliers
            val list = target.value.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = normalized else list.add(0, normalized)
            target.value = list
            saveToDisk()
            id
        }
    }

    override suspend fun deleteParty(isCustomer: Boolean, partyId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val target = if (isCustomer) _customers else _suppliers
            target.value = target.value.filterNot { it.id == partyId }
            saveToDisk()
        }
    }

    override suspend fun saveSale(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentCustomers: List<Party>
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(invoice.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            val prods = _products.value.toMutableList()
            for (line in invoice.items) {
                val prod = prods.firstOrNull { it.id == line.productId }
                if (prod != null && line.quantity > prod.stockQuantity) {
                    throw IllegalArgumentException("${prod.name} এর পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stockQuantity})")
                }
            }

            val notifs = _notifications.value.toMutableList()
            for (line in invoice.items) {
                val idx = prods.indexOfFirst { it.id == line.productId }
                if (idx >= 0) {
                    val prod = prods[idx]
                    val newQty = (prod.stockQuantity - line.quantity).coerceAtLeast(0L)
                    prods[idx] = prod.copy(stockQuantity = newQty)
                    if (newQty <= prod.lowStockThreshold) {
                        notifs.add(
                            0,
                            AppNotification(
                                id = newId(),
                                category = "SYSTEM",
                                title = if (newQty == 0L) "স্টক শেষ: ${prod.name}" else "কম স্টক সতর্কতা: ${prod.name}",
                                message = "বর্তমান স্টক: $newQty ${prod.unit}",
                                read = false,
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            _products.value = prods

            if (invoice.partyId.isNotBlank()) {
                val custs = _customers.value.toMutableList()
                val cIdx = custs.indexOfFirst { it.id == invoice.partyId }
                if (cIdx >= 0) {
                    val c = custs[cIdx]
                    custs[cIdx] = c.copy(
                        totalAmount = c.totalAmount + invoice.grandTotal,
                        paidAmount = c.paidAmount + invoice.paidAmount
                    )
                    _customers.value = custs
                }
            }

            val savedDoc = invoice.copy(id = newId())
            _sales.value = listOf(savedDoc) + _sales.value
            notifs.add(
                0,
                AppNotification(
                    id = newId(),
                    category = "TRANSACTIONS",
                    title = "নতুন বিক্রয়: ${invoice.invoiceNumber}",
                    message = "${invoice.partyName} — ৳${invoice.grandTotal.toLong()}",
                    read = false,
                    dateMillis = System.currentTimeMillis()
                )
            )
            _notifications.value = notifs
            saveToDisk()
        }
    }

    override suspend fun savePurchase(
        invoice: InvoiceDocument,
        currentProducts: List<Product>,
        currentSuppliers: List<Party>
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(invoice.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            val prods = _products.value.toMutableList()
            for (line in invoice.items) {
                val idx = prods.indexOfFirst { it.id == line.productId }
                if (idx >= 0) {
                    val prod = prods[idx]
                    prods[idx] = prod.copy(
                        stockQuantity = prod.stockQuantity + line.quantity,
                        purchasePrice = line.unitPrice
                    )
                }
            }
            _products.value = prods

            if (invoice.partyId.isNotBlank()) {
                val sups = _suppliers.value.toMutableList()
                val sIdx = sups.indexOfFirst { it.id == invoice.partyId }
                if (sIdx >= 0) {
                    val s = sups[sIdx]
                    sups[sIdx] = s.copy(
                        totalAmount = s.totalAmount + invoice.grandTotal,
                        paidAmount = s.paidAmount + invoice.paidAmount
                    )
                    _suppliers.value = sups
                }
            }

            _purchases.value = listOf(invoice.copy(id = newId())) + _purchases.value
            _notifications.value = listOf(
                AppNotification(
                    id = newId(),
                    category = "TRANSACTIONS",
                    title = "নতুন ক্রয়: ${invoice.invoiceNumber}",
                    message = "${invoice.partyName} — ৳${invoice.grandTotal.toLong()}",
                    read = false,
                    dateMillis = System.currentTimeMillis()
                )
            ) + _notifications.value
            saveToDisk()
        }
    }

    override suspend fun saveCashMemo(
        memo: InvoiceDocument,
        currentProducts: List<Product>
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(memo.items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
            val prods = _products.value.toMutableList()
            for (line in memo.items) {
                val prod = prods.firstOrNull { it.id == line.productId }
                if (prod != null && line.quantity > prod.stockQuantity) {
                    throw IllegalArgumentException("${prod.name} এর পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stockQuantity})")
                }
            }
            for (line in memo.items) {
                val idx = prods.indexOfFirst { it.id == line.productId }
                if (idx >= 0) {
                    val prod = prods[idx]
                    prods[idx] = prod.copy(stockQuantity = (prod.stockQuantity - line.quantity).coerceAtLeast(0L))
                }
            }
            _products.value = prods
            _cashMemos.value = listOf(memo.copy(id = newId())) + _cashMemos.value
            _notifications.value = listOf(
                AppNotification(
                    id = newId(),
                    category = "TRANSACTIONS",
                    title = "ক্যাশ মেমো: ${memo.invoiceNumber}",
                    message = "${memo.partyName} — ৳${memo.grandTotal.toLong()}",
                    read = false,
                    dateMillis = System.currentTimeMillis()
                )
            ) + _notifications.value
            saveToDisk()
        }
    }

    override suspend fun saveReceipt(receipt: Receipt, currentCustomers: List<Party>): Result<Unit> = mutex.withLock {
        runCatching {
            require(receipt.amount > 0.0) { "রসিদের পরিমাণ ০ এর বেশি হতে হবে" }
            _receipts.value = listOf(receipt.copy(id = newId())) + _receipts.value

            if (receipt.customerId.isNotBlank()) {
                val custs = _customers.value.toMutableList()
                val cIdx = custs.indexOfFirst { it.id == receipt.customerId }
                if (cIdx >= 0) {
                    val c = custs[cIdx]
                    custs[cIdx] = c.copy(paidAmount = c.paidAmount + receipt.amount)
                    _customers.value = custs
                }
            }

            _ledger.value = listOf(
                LedgerEntry(
                    id = newId(),
                    entryType = "PAYMENT_IN",
                    accountName = "বকেয়া আদায় (${receipt.receiptNumber})",
                    partyId = receipt.customerId,
                    partyName = receipt.customerName.trim(),
                    description = receipt.notes,
                    amount = receipt.amount,
                    paymentMethod = receipt.paymentMethod,
                    paymentStatus = receipt.paymentStatus,
                    dateMillis = receipt.dateMillis
                )
            ) + _ledger.value

            _notifications.value = listOf(
                AppNotification(
                    id = newId(),
                    category = "TRANSACTIONS",
                    title = "রসিদ সংরক্ষিত: ${receipt.receiptNumber}",
                    message = "${receipt.customerName} — ৳${receipt.amount.toLong()}",
                    read = false,
                    dateMillis = System.currentTimeMillis()
                )
            ) + _notifications.value
            saveToDisk()
        }
    }

    override suspend fun saveLedgerEntry(entry: LedgerEntry): Result<Unit> = mutex.withLock {
        runCatching {
            require(entry.accountName.isNotBlank()) { "হিসাবের নাম আবশ্যক" }
            require(entry.partyName.isNotBlank()) { "পক্ষের নাম আবশ্যক" }
            val id = entry.id.ifBlank { newId() }
            val normalized = entry.copy(id = id, accountName = entry.accountName.trim(), partyName = entry.partyName.trim())
            val list = _ledger.value.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = normalized else list.add(0, normalized)
            _ledger.value = list
            saveToDisk()
        }
    }

    override suspend fun deleteLedgerEntry(entryId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _ledger.value = _ledger.value.filterNot { it.id == entryId }
            saveToDisk()
        }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _notifications.value = _notifications.value.map {
                if (it.id == notificationId) it.copy(read = true) else it
            }
            saveToDisk()
        }
    }

    override suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> = mutex.withLock {
        runCatching {
            _notifications.value = _notifications.value.map { it.copy(read = true) }
            saveToDisk()
        }
    }

    override suspend fun deleteNotification(notificationId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _notifications.value = _notifications.value.filterNot { it.id == notificationId }
            saveToDisk()
        }
    }

    override suspend fun resetAllData(): Result<Unit> = mutex.withLock {
        runCatching {
            _products.value = emptyList()
            _customers.value = emptyList()
            _suppliers.value = emptyList()
            _sales.value = emptyList()
            _purchases.value = emptyList()
            _cashMemos.value = emptyList()
            _receipts.value = emptyList()
            _ledger.value = emptyList()
            _notifications.value = emptyList()
            saveToDisk()
        }
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    private suspend fun saveToDisk() = withContext(Dispatchers.IO) {
        val root = JSONObject()
        _profile.value?.let { p ->
            root.put("profile", JSONObject().apply {
                put("businessName", p.businessName)
                put("ownerName", p.ownerName)
                put("phone", p.phone)
                put("email", p.email)
                put("address", p.address)
                put("businessType", p.businessType)
                put("currency", p.currency)
                put("language", p.language)
                put("darkMode", p.darkMode)
                put("pinEnabled", p.pinEnabled)
                put("pinCode", p.pinCode)
                put("subscriptionTier", p.subscriptionTier)
                put("logoUri", p.logoUri)
                put("categories", JSONArray(p.categories))
            })
        }
        root.put("products", JSONArray().apply {
            _products.value.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("code", p.code)
                    put("category", p.category)
                    put("purchasePrice", p.purchasePrice)
                    put("sellingPrice", p.sellingPrice)
                    put("stockQuantity", p.stockQuantity)
                    put("lowStockThreshold", p.lowStockThreshold)
                    put("unit", p.unit)
                    put("description", p.description)
                    put("imageUri", p.imageUri)
                })
            }
        })
        root.put("customers", partiesToJson(_customers.value))
        root.put("suppliers", partiesToJson(_suppliers.value))
        root.put("sales", invoicesToJson(_sales.value))
        root.put("purchases", invoicesToJson(_purchases.value))
        root.put("cash_memos", invoicesToJson(_cashMemos.value))
        root.put("receipts", JSONArray().apply {
            _receipts.value.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("receiptNumber", r.receiptNumber)
                    put("customerId", r.customerId)
                    put("customerName", r.customerName)
                    put("amount", r.amount)
                    put("paymentMethod", r.paymentMethod)
                    put("paymentStatus", r.paymentStatus)
                    put("notes", r.notes)
                    put("dateMillis", r.dateMillis)
                })
            }
        })
        root.put("ledger", JSONArray().apply {
            _ledger.value.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("entryType", l.entryType)
                    put("accountName", l.accountName)
                    put("partyId", l.partyId)
                    put("partyName", l.partyName)
                    put("description", l.description)
                    put("amount", l.amount)
                    put("paymentMethod", l.paymentMethod)
                    put("paymentStatus", l.paymentStatus)
                    put("dateMillis", l.dateMillis)
                })
            }
        })
        root.put("notifications", JSONArray().apply {
            _notifications.value.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("category", n.category)
                    put("title", n.title)
                    put("message", n.message)
                    put("read", n.read)
                    put("dateMillis", n.dateMillis)
                })
            }
        })
        storeFile.writeText(root.toString())
    }

    private fun loadFromDiskSync() {
        if (!storeFile.exists()) return
        runCatching {
            val root = JSONObject(storeFile.readText())
            root.optJSONObject("profile")?.let { o ->
                val cats = mutableListOf<String>()
                o.optJSONArray("categories")?.let { arr ->
                    for (i in 0 until arr.length()) cats.add(arr.getString(i))
                }
                _profile.value = BusinessProfile(
                    id = "local_user",
                    userId = "local_user",
                    businessName = o.optString("businessName", "আমার ব্যবসা"),
                    ownerName = o.optString("ownerName", "ব্যবসায়ী"),
                    phone = o.optString("phone", ""),
                    email = o.optString("email", ""),
                    address = o.optString("address", ""),
                    businessType = o.optString("businessType", "খুচরা ও পাইকারি"),
                    currency = o.optString("currency", "BDT (৳)"),
                    language = o.optString("language", "bn"),
                    darkMode = o.optBoolean("darkMode", false),
                    pinEnabled = o.optBoolean("pinEnabled", false),
                    pinCode = o.optString("pinCode", ""),
                    subscriptionTier = o.optString("subscriptionTier", "FREE"),
                    logoUri = o.optString("logoUri", ""),
                    categories = if (cats.isEmpty()) BusinessProfile().categories else cats
                )
            }
            root.optJSONArray("products")?.let { arr ->
                _products.value = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    Product(
                        id = o.optString("id", newId()),
                        name = o.optString("name", ""),
                        code = o.optString("code", ""),
                        category = o.optString("category", "অন্যান্য"),
                        purchasePrice = o.optDouble("purchasePrice", 0.0),
                        sellingPrice = o.optDouble("sellingPrice", 0.0),
                        stockQuantity = o.optLong("stockQuantity", 0L),
                        lowStockThreshold = o.optLong("lowStockThreshold", 5L),
                        unit = o.optString("unit", "পিস"),
                        description = o.optString("description", ""),
                        imageUri = o.optString("imageUri", "")
                    )
                }
            }
            root.optJSONArray("customers")?.let { _customers.value = jsonToParties(it) }
            root.optJSONArray("suppliers")?.let { _suppliers.value = jsonToParties(it) }
            root.optJSONArray("sales")?.let { _sales.value = jsonToInvoices(it) }
            root.optJSONArray("purchases")?.let { _purchases.value = jsonToInvoices(it) }
            root.optJSONArray("cash_memos")?.let { _cashMemos.value = jsonToInvoices(it) }
            root.optJSONArray("receipts")?.let { arr ->
                _receipts.value = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    Receipt(
                        id = o.optString("id", newId()),
                        receiptNumber = o.optString("receiptNumber", ""),
                        customerId = o.optString("customerId", ""),
                        customerName = o.optString("customerName", ""),
                        amount = o.optDouble("amount", 0.0),
                        paymentMethod = o.optString("paymentMethod", "Cash"),
                        paymentStatus = o.optString("paymentStatus", "PAID"),
                        notes = o.optString("notes", ""),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis())
                    )
                }
            }
            root.optJSONArray("ledger")?.let { arr ->
                _ledger.value = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    LedgerEntry(
                        id = o.optString("id", newId()),
                        entryType = o.optString("entryType", "EXPENSE"),
                        accountName = o.optString("accountName", ""),
                        partyId = o.optString("partyId", ""),
                        partyName = o.optString("partyName", ""),
                        description = o.optString("description", ""),
                        amount = o.optDouble("amount", 0.0),
                        paymentMethod = o.optString("paymentMethod", "Cash"),
                        paymentStatus = o.optString("paymentStatus", "PAID"),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis())
                    )
                }
            }
            root.optJSONArray("notifications")?.let { arr ->
                _notifications.value = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    AppNotification(
                        id = o.optString("id", newId()),
                        category = o.optString("category", "TRANSACTIONS"),
                        title = o.optString("title", ""),
                        message = o.optString("message", ""),
                        read = o.optBoolean("read", false),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis())
                    )
                }
            }
        }
    }

    private fun partiesToJson(list: List<Party>): JSONArray = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("phone", p.phone)
                put("address", p.address)
                put("totalAmount", p.totalAmount)
                put("paidAmount", p.paidAmount)
                put("notes", p.notes)
            })
        }
    }

    private fun jsonToParties(arr: JSONArray): List<Party> = (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        Party(
            id = o.optString("id", newId()),
            name = o.optString("name", ""),
            phone = o.optString("phone", ""),
            address = o.optString("address", ""),
            totalAmount = o.optDouble("totalAmount", 0.0),
            paidAmount = o.optDouble("paidAmount", 0.0),
            notes = o.optString("notes", "")
        )
    }

    private fun invoicesToJson(list: List<InvoiceDocument>): JSONArray = JSONArray().apply {
        list.forEach { d ->
            put(JSONObject().apply {
                put("id", d.id)
                put("invoiceNumber", d.invoiceNumber)
                put("partyId", d.partyId)
                put("partyName", d.partyName)
                put("totalQuantity", d.totalQuantity)
                put("subtotal", d.subtotal)
                put("discount", d.discount)
                put("tax", d.tax)
                put("grandTotal", d.grandTotal)
                put("paidAmount", d.paidAmount)
                put("dueAmount", d.dueAmount)
                put("totalCost", d.totalCost)
                put("paymentMethod", d.paymentMethod)
                put("paymentStatus", d.paymentStatus)
                put("notes", d.notes)
                put("dateMillis", d.dateMillis)
                put("items", JSONArray().apply {
                    d.items.forEach { item ->
                        put(JSONObject().apply {
                            put("productId", item.productId)
                            put("productName", item.productName)
                            put("quantity", item.quantity)
                            put("unitPrice", item.unitPrice)
                            put("costPrice", item.costPrice)
                            put("lineTotal", item.lineTotal)
                        })
                    }
                })
            })
        }
    }

    private fun jsonToInvoices(arr: JSONArray): List<InvoiceDocument> = (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        val itemsArr = o.optJSONArray("items")
        val items = if (itemsArr == null) emptyList() else (0 until itemsArr.length()).map { j ->
            val itObj = itemsArr.getJSONObject(j)
            InvoiceLineItem(
                productId = itObj.optString("productId", ""),
                productName = itObj.optString("productName", ""),
                quantity = itObj.optLong("quantity", 0L),
                unitPrice = itObj.optDouble("unitPrice", 0.0),
                costPrice = itObj.optDouble("costPrice", 0.0),
                lineTotal = itObj.optDouble("lineTotal", 0.0)
            )
        }
        InvoiceDocument(
            id = o.optString("id", newId()),
            invoiceNumber = o.optString("invoiceNumber", ""),
            partyId = o.optString("partyId", ""),
            partyName = o.optString("partyName", ""),
            items = items,
            totalQuantity = o.optLong("totalQuantity", 0L),
            subtotal = o.optDouble("subtotal", 0.0),
            discount = o.optDouble("discount", 0.0),
            tax = o.optDouble("tax", 0.0),
            grandTotal = o.optDouble("grandTotal", 0.0),
            paidAmount = o.optDouble("paidAmount", 0.0),
            dueAmount = o.optDouble("dueAmount", 0.0),
            totalCost = o.optDouble("totalCost", 0.0),
            paymentMethod = o.optString("paymentMethod", "Cash"),
            paymentStatus = o.optString("paymentStatus", "PAID"),
            notes = o.optString("notes", ""),
            dateMillis = o.optLong("dateMillis", System.currentTimeMillis())
        )
    }
}
