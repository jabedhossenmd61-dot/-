package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.formatTaka
import com.example.core.tr
import com.example.data.model.InvoiceDocument
import com.example.data.model.InvoiceLineItem
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen

enum class InvoiceFormMode { SALE, PURCHASE, CASH_MEMO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewInvoiceFormDialog(
    mode: InvoiceFormMode,
    lang: String,
    defaultNumber: String,
    parties: List<Party>,
    products: List<Product>,
    onQuickAddParty: (String, String, (String) -> Unit) -> Unit,
    onSave: (InvoiceDocument, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var invoiceNumber by remember { mutableStateOf(defaultNumber) }
    var selectedParty by remember { mutableStateOf<Party?>(null) }
    var partyExpanded by remember { mutableStateOf(false) }
    var customPartyName by remember { mutableStateOf(if (mode == InvoiceFormMode.PURCHASE) "নগদ সরবরাহকারী" else "নগদ ক্রেতা") }
    var showQuickAddParty by remember { mutableStateOf(false) }
    var quickName by remember { mutableStateOf("") }
    var quickPhone by remember { mutableStateOf("") }

    var productQuery by remember { mutableStateOf("") }
    var productExpanded by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }

    val lineItems = remember { mutableStateListOf<InvoiceLineItem>() }

    var discountText by remember { mutableStateOf("0") }
    var taxText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("") }
    var paidManuallyEdited by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var methodExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val subtotal = lineItems.sumOf { it.lineTotal }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val tax = (taxText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val grandTotal = (subtotal - discount + tax).coerceAtLeast(0.0)
    val effectivePaid = if (paidManuallyEdited) {
        (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
    } else {
        grandTotal
    }
    val dueAmount = (grandTotal - effectivePaid).coerceAtLeast(0.0)
    val paymentStatus = when {
        dueAmount <= 0.0 && grandTotal > 0.0 -> "PAID"
        effectivePaid > 0.0 && dueAmount > 0.0 -> "PARTIAL"
        grandTotal == 0.0 -> "PAID"
        else -> "DUE"
    }

    val title = when (mode) {
        InvoiceFormMode.SALE -> tr(lang, "নতুন বিক্রয়", "New Sale")
        InvoiceFormMode.PURCHASE -> tr(lang, "নতুন ক্রয়", "New Purchase")
        InvoiceFormMode.CASH_MEMO -> tr(lang, "নতুন ক্যাশ মেমো", "New Cash Memo")
    }
    val partyLabel = if (mode == InvoiceFormMode.PURCHASE) {
        tr(lang, "সরবরাহকারী", "Supplier")
    } else {
        tr(lang, "ক্রেতা", "Customer")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PrimaryGreen)

                OutlinedTextField(
                    value = invoiceNumber,
                    onValueChange = { invoiceNumber = it },
                    label = { Text(tr(lang, "ইনভয়েস / মেমো নং *", "Invoice / Memo # *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Party Selection + Quick Add
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = partyExpanded,
                        onExpandedChange = { partyExpanded = !partyExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedParty?.name ?: customPartyName,
                            onValueChange = {
                                selectedParty = null
                                customPartyName = it
                            },
                            label = { Text(partyLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = partyExpanded,
                            onDismissRequest = { partyExpanded = false }
                        ) {
                            parties.forEach { party ->
                                DropdownMenuItem(
                                    text = { Text("${party.name} (${party.phone})") },
                                    onClick = {
                                        selectedParty = party
                                        customPartyName = party.name
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showQuickAddParty = !showQuickAddParty },
                        modifier = Modifier.testTag("quick_add_party_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Add $partyLabel", tint = PrimaryGreen)
                    }
                }

                if (showQuickAddParty) {
                    Card(colors = CardDefaults.cardColors(containerColor = LightGreen)) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(tr(lang, "নতুন $partyLabel যোগ করুন", "Quick Add $partyLabel"), fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = quickName,
                                onValueChange = { quickName = it },
                                label = { Text(tr(lang, "নাম *", "Name *")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = quickPhone,
                                onValueChange = { quickPhone = it },
                                label = { Text(tr(lang, "মোবাইল", "Phone")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { showQuickAddParty = false }) {
                                    Text(tr(lang, "বাতিল", "Cancel"))
                                }
                                Button(
                                    onClick = {
                                        if (quickName.isNotBlank()) {
                                            val nameSnapshot = quickName.trim()
                                            onQuickAddParty(nameSnapshot, quickPhone.trim()) { newId ->
                                                val created = Party(id = newId, name = nameSnapshot, phone = quickPhone.trim())
                                                selectedParty = created
                                                customPartyName = created.name
                                            }
                                            quickName = ""
                                            quickPhone = ""
                                            showQuickAddParty = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                                ) {
                                    Text(tr(lang, "যোগ করুন", "Add"))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(tr(lang, "পণ্য নির্বাচন করুন", "Select Products"), fontWeight = FontWeight.Bold)

                // Product picker
                val filteredProducts = products.filter {
                    productQuery.isBlank() ||
                        it.name.contains(productQuery, ignoreCase = true) ||
                        it.code.contains(productQuery, ignoreCase = true)
                }
                ExposedDropdownMenuBox(
                    expanded = productExpanded,
                    onExpandedChange = { productExpanded = !productExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedProduct?.name ?: productQuery,
                        onValueChange = {
                            selectedProduct = null
                            productQuery = it
                            productExpanded = true
                        },
                        label = { Text(tr(lang, "পণ্য খুঁজুন (নাম/কোড)", "Search Product (name/code)")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false }
                    ) {
                        if (filteredProducts.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text(tr(lang, "কোনো পণ্য পাওয়া যায়নি", "No products found")) },
                                onClick = { productExpanded = false }
                            )
                        } else {
                            filteredProducts.take(20).forEach { prod ->
                                val defaultPrice = if (mode == InvoiceFormMode.PURCHASE) prod.purchasePrice else prod.sellingPrice
                                DropdownMenuItem(
                                    text = {
                                        Text("${prod.name} (${tr(lang, "স্টক", "Stock")}: ${prod.stockQuantity}) — ${formatTaka(defaultPrice)}")
                                    },
                                    onClick = {
                                        selectedProduct = prod
                                        productQuery = prod.name
                                        priceText = defaultPrice.toString()
                                        productExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text(tr(lang, "পরিমাণ", "Qty")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(tr(lang, "একক মূল্য (৳)", "Unit Price (৳)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    Button(
                        onClick = {
                            validationError = null
                            val qty = qtyText.toLongOrNull() ?: 0L
                            val unitPrice = priceText.toDoubleOrNull() ?: -1.0
                            val prod = selectedProduct
                            val itemName = prod?.name ?: productQuery.trim()
                            if (itemName.isBlank() || qty <= 0L || unitPrice < 0.0) {
                                validationError = tr(lang, "সঠিক পণ্য, পরিমাণ ও মূল্য দিন।", "Enter valid product, quantity & price.")
                                return@Button
                            }
                            if (mode != InvoiceFormMode.PURCHASE && prod != null) {
                                val alreadyInCart = lineItems.filter { it.productId == prod.id }.sumOf { it.quantity }
                                if (alreadyInCart + qty > prod.stockQuantity) {
                                    validationError = tr(
                                        lang,
                                        "${prod.name} এর পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stockQuantity})",
                                        "Insufficient stock for ${prod.name} (Available: ${prod.stockQuantity})"
                                    )
                                    return@Button
                                }
                            }
                            lineItems.add(
                                InvoiceLineItem(
                                    productId = prod?.id.orEmpty(),
                                    productName = itemName,
                                    quantity = qty,
                                    unitPrice = unitPrice,
                                    costPrice = prod?.purchasePrice ?: unitPrice,
                                    lineTotal = qty * unitPrice
                                )
                            )
                            selectedProduct = null
                            productQuery = ""
                            qtyText = "1"
                            priceText = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add item")
                    }
                }

                // Line items summary
                lineItems.forEachIndexed { idx, line ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.productName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${line.quantity} x ${formatTaka(line.unitPrice)} = ${formatTaka(line.lineTotal)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { lineItems.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = ExpenseRose)
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text(tr(lang, "ছাড় (৳)", "Discount (৳)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (mode == InvoiceFormMode.SALE) {
                        OutlinedTextField(
                            value = taxText,
                            onValueChange = { taxText = it },
                            label = { Text(tr(lang, "ভ্যাট/ট্যাক্স (৳)", "Tax (৳)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LightGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr(lang, "সাবটোটাল", "Subtotal"))
                            Text(formatTaka(subtotal), fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr(lang, "সর্বমোট", "Grand Total"), fontWeight = FontWeight.Bold, color = PrimaryGreen)
                            Text(formatTaka(grandTotal), fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr(lang, "বাকি", "Due Amount"), color = if (dueAmount > 0) ExpenseRose else PrimaryGreen)
                            Text(formatTaka(dueAmount), fontWeight = FontWeight.Bold, color = if (dueAmount > 0) ExpenseRose else PrimaryGreen)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = if (paidManuallyEdited) paidText else if (grandTotal > 0) grandTotal.toString() else "",
                        onValueChange = {
                            paidManuallyEdited = true
                            paidText = it
                        },
                        label = { Text(tr(lang, "পরিশোধিত (৳)", "Paid (৳)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    val methods = listOf("Cash", "bKash", "Nagad", "Rocket", "Bank Transfer", "Card")
                    ExposedDropdownMenuBox(
                        expanded = methodExpanded,
                        onExpandedChange = { methodExpanded = !methodExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = paymentMethod,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr(lang, "মাধ্যম", "Method")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = methodExpanded,
                            onDismissRequest = { methodExpanded = false }
                        ) {
                            methods.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m) },
                                    onClick = {
                                        paymentMethod = m
                                        methodExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(tr(lang, "নোট (ঐচ্ছিক)", "Notes (Optional)")) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(validationError!!, color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }

                fun buildDoc(): InvoiceDocument? {
                    if (invoiceNumber.isBlank()) {
                        validationError = tr(lang, "ইনভয়েস নম্বর দিন।", "Invoice number required.")
                        return null
                    }
                    if (lineItems.isEmpty()) {
                        validationError = tr(lang, "অন্তত একটি পণ্য যোগ করুন।", "Add at least one product.")
                        return null
                    }
                    val totalCost = lineItems.sumOf { it.costPrice * it.quantity }
                    return InvoiceDocument(
                        invoiceNumber = invoiceNumber.trim(),
                        partyId = selectedParty?.id.orEmpty(),
                        partyName = (selectedParty?.name ?: customPartyName).ifBlank { "Cash Party" },
                        items = lineItems.toList(),
                        totalQuantity = lineItems.sumOf { it.quantity },
                        subtotal = subtotal,
                        discount = discount,
                        tax = tax,
                        grandTotal = grandTotal,
                        paidAmount = effectivePaid,
                        dueAmount = dueAmount,
                        totalCost = totalCost,
                        paymentMethod = paymentMethod,
                        paymentStatus = paymentStatus,
                        notes = notes.trim(),
                        dateMillis = System.currentTimeMillis()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text(tr(lang, "বাতিল", "Cancel"))
                    }
                    Button(
                        onClick = { buildDoc()?.let { onSave(it, false) } },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_invoice_button")
                    ) {
                        Text(tr(lang, "সংরক্ষণ", "Save"))
                    }
                    Button(
                        onClick = { buildDoc()?.let { onSave(it, true) } },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(lang, "প্রিন্ট", "Save & Print"))
                    }
                }
            }
        }
    }
}
