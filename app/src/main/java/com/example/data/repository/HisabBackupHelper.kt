package com.example.data.repository

import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import org.json.JSONArray
import org.json.JSONObject

object HisabBackupHelper {

    fun exportToJson(
        profile: BusinessProfile,
        products: List<Product>,
        customers: List<Party>,
        suppliers: List<Party>,
        ledgerEntries: List<LedgerEntry>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val bizJson = JSONObject().apply {
            put("businessName", profile.businessName)
            put("ownerName", profile.ownerName)
            put("phone", profile.phone)
            put("email", profile.email)
            put("address", profile.address)
            put("businessType", profile.businessType)
            put("language", profile.language)
        }
        root.put("businessProfile", bizJson)

        val prodArr = JSONArray()
        products.forEach { p ->
            prodArr.put(JSONObject().apply {
                put("name", p.name)
                put("code", p.code)
                put("category", p.category)
                put("purchasePrice", p.purchasePrice)
                put("sellingPrice", p.sellingPrice)
                put("stockQuantity", p.stockQuantity)
                put("lowStockThreshold", p.lowStockThreshold)
                put("unit", p.unit)
                put("description", p.description)
            })
        }
        root.put("products", prodArr)

        val custArr = JSONArray()
        customers.forEach { c ->
            custArr.put(JSONObject().apply {
                put("name", c.name)
                put("phone", c.phone)
                put("address", c.address)
                put("totalAmount", c.totalAmount)
                put("paidAmount", c.paidAmount)
                put("notes", c.notes)
            })
        }
        root.put("customers", custArr)

        val supArr = JSONArray()
        suppliers.forEach { s ->
            supArr.put(JSONObject().apply {
                put("name", s.name)
                put("phone", s.phone)
                put("address", s.address)
                put("totalAmount", s.totalAmount)
                put("paidAmount", s.paidAmount)
                put("notes", s.notes)
            })
        }
        root.put("suppliers", supArr)

        val ledArr = JSONArray()
        ledgerEntries.forEach { l ->
            ledArr.put(JSONObject().apply {
                put("entryType", l.entryType)
                put("accountName", l.accountName)
                put("partyName", l.partyName)
                put("description", l.description)
                put("amount", l.amount)
                put("paymentMethod", l.paymentMethod)
                put("paymentStatus", l.paymentStatus)
                put("dateMillis", l.dateMillis)
            })
        }
        root.put("ledgerEntries", ledArr)

        return root.toString(2)
    }

    suspend fun restoreFromJson(
        jsonString: String,
        repository: HisabDataSource,
        currentProfile: BusinessProfile
    ): Result<Int> = runCatching {
        val root = JSONObject(jsonString)
        var restoredCount = 0

        root.optJSONObject("businessProfile")?.let { biz ->
            repository.updateProfile(
                currentProfile.copy(
                    businessName = biz.optString("businessName", currentProfile.businessName),
                    ownerName = biz.optString("ownerName", currentProfile.ownerName),
                    phone = biz.optString("phone", currentProfile.phone),
                    address = biz.optString("address", currentProfile.address),
                    businessType = biz.optString("businessType", currentProfile.businessType)
                )
            )
        }

        val products = root.optJSONArray("products")
        if (products != null) {
            for (i in 0 until products.length()) {
                val o = products.getJSONObject(i)
                repository.saveProduct(
                    Product(
                        name = o.getString("name"),
                        code = o.getString("code"),
                        category = o.optString("category", "অন্যান্য"),
                        purchasePrice = o.optDouble("purchasePrice", 0.0),
                        sellingPrice = o.optDouble("sellingPrice", 0.0),
                        stockQuantity = o.optLong("stockQuantity", 0L),
                        lowStockThreshold = o.optLong("lowStockThreshold", 5L),
                        unit = o.optString("unit", "পিস"),
                        description = o.optString("description", "")
                    )
                )
                restoredCount++
            }
        }

        val customers = root.optJSONArray("customers")
        if (customers != null) {
            for (i in 0 until customers.length()) {
                val o = customers.getJSONObject(i)
                repository.saveParty(
                    isCustomer = true,
                    party = Party(
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        notes = o.optString("notes", "")
                    )
                )
                restoredCount++
            }
        }

        val suppliers = root.optJSONArray("suppliers")
        if (suppliers != null) {
            for (i in 0 until suppliers.length()) {
                val o = suppliers.getJSONObject(i)
                repository.saveParty(
                    isCustomer = false,
                    party = Party(
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        notes = o.optString("notes", "")
                    )
                )
                restoredCount++
            }
        }

        val ledgers = root.optJSONArray("ledgerEntries")
        if (ledgers != null) {
            for (i in 0 until ledgers.length()) {
                val o = ledgers.getJSONObject(i)
                repository.saveLedgerEntry(
                    LedgerEntry(
                        entryType = o.optString("entryType", "EXPENSE"),
                        accountName = o.optString("accountName", "General"),
                        partyName = o.optString("partyName", "Cash"),
                        description = o.optString("description", ""),
                        amount = o.optDouble("amount", 0.0),
                        paymentMethod = o.optString("paymentMethod", "Cash"),
                        paymentStatus = o.optString("paymentStatus", "PAID"),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }
        restoredCount
    }

    fun exportReportCsv(
        sales: List<InvoiceDocument>,
        purchases: List<InvoiceDocument>,
        receipts: List<Receipt>,
        ledgerEntries: List<LedgerEntry>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Type,Number/Account,Party,DateMillis,Total,Paid,Due,Status")
        sales.forEach {
            sb.appendLine("SALE,${csv(it.invoiceNumber)},${csv(it.partyName)},${it.dateMillis},${it.grandTotal},${it.paidAmount},${it.dueAmount},${it.paymentStatus}")
        }
        purchases.forEach {
            sb.appendLine("PURCHASE,${csv(it.invoiceNumber)},${csv(it.partyName)},${it.dateMillis},${it.grandTotal},${it.paidAmount},${it.dueAmount},${it.paymentStatus}")
        }
        receipts.forEach {
            sb.appendLine("RECEIPT,${csv(it.receiptNumber)},${csv(it.customerName)},${it.dateMillis},${it.amount},${it.amount},0,${it.paymentStatus}")
        }
        ledgerEntries.forEach {
            sb.appendLine("${it.entryType},${csv(it.accountName)},${csv(it.partyName)},${it.dateMillis},${it.amount},${it.amount},0,${it.paymentStatus}")
        }
        return sb.toString()
    }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
