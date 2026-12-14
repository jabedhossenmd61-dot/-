package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.PrintAndExportUtils
import com.example.core.formatCompactTaka
import com.example.core.formatDateTime
import com.example.core.formatTaka
import com.example.core.isToday
import com.example.core.matchesDateFilter
import com.example.core.tr
import com.example.data.model.BusinessProfile
import com.example.data.model.DateFilter
import com.example.data.model.InvoiceDocument
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import com.example.ui.components.CustomDateRangeDialog
import com.example.ui.components.DateFilterChipsRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.PurchaseAmber
import com.example.ui.theme.PurchaseAmberContainer
import com.example.ui.theme.SalesBlue
import com.example.ui.theme.SalesBlueContainer

@Composable
fun InvoiceManagementScreen(
    mode: InvoiceFormMode,
    profile: BusinessProfile,
    invoices: List<InvoiceDocument>,
    parties: List<Party>,
    products: List<Product>,
    onQuickAddParty: (String, String, (String) -> Unit) -> Unit,
    onSaveInvoice: (InvoiceDocument, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lang = profile.language
    var query by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
    var customRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var detailInvoice by remember { mutableStateOf<InvoiceDocument?>(null) }

    val filtered = invoices.filter { doc ->
        val matchesQuery = query.isBlank() ||
            doc.partyName.contains(query, ignoreCase = true) ||
            doc.invoiceNumber.contains(query, ignoreCase = true) ||
            doc.items.any { it.productName.contains(query, ignoreCase = true) }
        val matchesDate = matchesDateFilter(doc.dateMillis, dateFilter, customRange?.first, customRange?.second)
        matchesQuery && matchesDate
    }

    val todayAmount = invoices.filter { isToday(it.dateMillis) }.sumOf { it.grandTotal }
    val totalAmount = invoices.sumOf { it.grandTotal }
    val prefix = when (mode) {
        InvoiceFormMode.SALE -> "INV"
        InvoiceFormMode.PURCHASE -> "PUR"
        InvoiceFormMode.CASH_MEMO -> "CM"
    }
    val nextNumber = "$prefix-${1001 + invoices.size}"
    val primaryActionLabel = when (mode) {
        InvoiceFormMode.SALE -> tr(lang, "+ নতুন বিক্রয় করুন", "+ New Sale")
        InvoiceFormMode.PURCHASE -> tr(lang, "+ নতুন ক্রয় করুন", "+ New Purchase")
        InvoiceFormMode.CASH_MEMO -> tr(lang, "+ নতুন ক্যাশ মেমো", "+ New Cash Memo")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = when (mode) {
                        InvoiceFormMode.SALE -> tr(lang, "আজকের বিক্রয়", "Today's Sales")
                        InvoiceFormMode.PURCHASE -> tr(lang, "আজকের ক্রয়", "Today's Purchase")
                        InvoiceFormMode.CASH_MEMO -> tr(lang, "আজকের মেমো", "Today's Memos")
                    },
                    value = formatCompactTaka(todayAmount),
                    subtitle = "${invoices.count { isToday(it.dateMillis) }}",
                    icon = if (mode == InvoiceFormMode.PURCHASE) Icons.Default.ShoppingCart else Icons.Default.PointOfSale,
                    accentColor = if (mode == InvoiceFormMode.PURCHASE) PurchaseAmber else PrimaryGreen,
                    containerColor = if (mode == InvoiceFormMode.PURCHASE) PurchaseAmberContainer else LightGreen,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = when (mode) {
                        InvoiceFormMode.SALE -> tr(lang, "মোট বিক্রয়", "Total Sales")
                        InvoiceFormMode.PURCHASE -> tr(lang, "মোট ক্রয়", "Total Purchase")
                        InvoiceFormMode.CASH_MEMO -> tr(lang, "মোট মেমো", "Total Memos")
                    },
                    value = formatCompactTaka(totalAmount),
                    subtitle = "${invoices.size}",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    accentColor = SalesBlue,
                    containerColor = SalesBlueContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = if (mode == InvoiceFormMode.PURCHASE) tr(lang, "মোট সরবরাহকারী", "Total Suppliers") else tr(lang, "মোট ক্রেতা", "Total Customers"),
                    value = "${parties.size}",
                    subtitle = tr(lang, "সক্রিয়", "Active"),
                    icon = Icons.Default.People,
                    accentColor = SalesBlue,
                    containerColor = SalesBlueContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "মোট পণ্য", "Total Products"),
                    value = "${products.size}",
                    subtitle = tr(lang, "স্টক", "Stock"),
                    icon = Icons.Default.Inventory2,
                    accentColor = PrimaryGreen,
                    containerColor = LightGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("new_invoice_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(primaryActionLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }

        item {
            SearchInputField(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr(lang, "নাম, ইনভয়েস নং বা পণ্য খুঁজুন...", "Search party, invoice # or product...")
            )
            Spacer(modifier = Modifier.height(8.dp))
            DateFilterChipsRow(
                selected = dateFilter,
                lang = lang,
                onSelect = {
                    if (it == DateFilter.CUSTOM) showCustomDateDialog = true
                    dateFilter = it
                }
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = tr(lang, "কোনো রেকর্ড পাওয়া যায়নি", "No records found"),
                    subtitle = tr(lang, "নতুন হিসাব যোগ করতে উপরের বাটনে ক্লিক করুন।", "Tap the button above to create a new record.")
                )
            }
        } else {
            items(filtered, key = { it.id }) { doc ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.invoiceNumber, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                                Text(doc.partyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${tr(lang, "পরিমাণ", "Qty")}: ${doc.totalQuantity}  •  ${formatDateTime(doc.dateMillis, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatTaka(doc.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(status = doc.paymentStatus, lang = lang)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { detailInvoice = doc },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(tr(lang, "বিস্তারিত", "Details"))
                            }
                            OutlinedButton(
                                onClick = {
                                    val html = PrintAndExportUtils.buildInvoiceHtml(profile, doc, primaryActionLabel.removePrefix("+ "))
                                    PrintAndExportUtils.printHtmlDocument(context, doc.invoiceNumber, html)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print", modifier = Modifier.padding(end = 4.dp))
                                Text(tr(lang, "প্রিন্ট", "Print"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDateDialog) {
        CustomDateRangeDialog(
            lang = lang,
            onApply = { s, e ->
                customRange = s to e
                showCustomDateDialog = false
            },
            onDismiss = { showCustomDateDialog = false }
        )
    }

    if (showCreateDialog) {
        NewInvoiceFormDialog(
            mode = mode,
            lang = lang,
            defaultNumber = nextNumber,
            parties = parties,
            products = products,
            onQuickAddParty = onQuickAddParty,
            onSave = { doc, shouldPrint ->
                onSaveInvoice(doc) {
                    showCreateDialog = false
                    if (shouldPrint) {
                        val html = PrintAndExportUtils.buildInvoiceHtml(profile, doc, doc.invoiceNumber)
                        PrintAndExportUtils.printHtmlDocument(context, doc.invoiceNumber, html)
                    }
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    detailInvoice?.let { doc ->
        AlertDialog(
            onDismissRequest = { detailInvoice = null },
            title = { Text("${doc.invoiceNumber} — ${doc.partyName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatDateTime(doc.dateMillis, lang), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    doc.items.forEach { item ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.productName} (${item.quantity}x)")
                            Text(formatTaka(item.lineTotal), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(lang, "সর্বমোট", "Grand Total"), fontWeight = FontWeight.Bold)
                        Text(formatTaka(doc.grandTotal), fontWeight = FontWeight.Bold, color = PrimaryGreen)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(lang, "পরিশোধিত", "Paid"))
                        Text(formatTaka(doc.paidAmount))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(lang, "বাকি", "Due"))
                        Text(formatTaka(doc.dueAmount))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val html = PrintAndExportUtils.buildInvoiceHtml(profile, doc, doc.invoiceNumber)
                        PrintAndExportUtils.printHtmlDocument(context, doc.invoiceNumber, html)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text(tr(lang, "প্রিন্ট করুন", "Print"))
                }
            },
            dismissButton = {
                TextButton(onClick = { detailInvoice = null }) {
                    Text(tr(lang, "বন্ধ করুন", "Close"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptManagementScreen(
    profile: BusinessProfile,
    receipts: List<Receipt>,
    customers: List<Party>,
    onSaveReceipt: (Receipt, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lang = profile.language
    var query by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = receipts.filter { r ->
        (query.isBlank() || r.receiptNumber.contains(query, ignoreCase = true) || r.customerName.contains(query, ignoreCase = true)) &&
            matchesDateFilter(r.dateMillis, dateFilter)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("new_receipt_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "+ নতুন রসিদ তৈরি করুন", "+ New Receipt"), fontWeight = FontWeight.Bold)
            }
        }
        item {
            SearchInputField(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr(lang, "রসিদ নং বা ক্রেতার নাম খুঁজুন...", "Search receipt # or customer...")
            )
            Spacer(modifier = Modifier.height(8.dp))
            DateFilterChipsRow(selected = dateFilter, lang = lang, onSelect = { dateFilter = it })
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Receipt,
                    title = tr(lang, "কোনো রসিদ নেই", "No receipts yet"),
                    subtitle = tr(lang, "গ্রাহকের বকেয়া আদায়ের রসিদ তৈরি করুন।", "Create a customer payment receipt.")
                )
            }
        } else {
            items(filtered, key = { it.id }) { receipt ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(receipt.receiptNumber, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                            Text(receipt.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${receipt.paymentMethod} • ${formatDateTime(receipt.dateMillis, lang)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatTaka(receipt.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    val html = PrintAndExportUtils.buildReceiptHtml(profile, receipt)
                                    PrintAndExportUtils.printHtmlDocument(context, receipt.receiptNumber, html)
                                }
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print Receipt")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr(lang, "প্রিন্ট", "Print"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var recNumber by remember { mutableStateOf("RCP-${1001 + receipts.size}") }
        var selectedCust by remember { mutableStateOf<Party?>(null) }
        var customName by remember { mutableStateOf("") }
        var custExpanded by remember { mutableStateOf(false) }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("Cash") }
        var methodExpanded by remember { mutableStateOf(false) }
        var notes by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(tr(lang, "নতুন রসিদ", "New Payment Receipt"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = recNumber,
                        onValueChange = { recNumber = it },
                        label = { Text(tr(lang, "রসিদ নম্বর *", "Receipt # *")) },
                        singleLine = true
                    )
                    ExposedDropdownMenuBox(
                        expanded = custExpanded,
                        onExpandedChange = { custExpanded = !custExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCust?.name ?: customName,
                            onValueChange = {
                                selectedCust = null
                                customName = it
                            },
                            label = { Text(tr(lang, "ক্রেতা *", "Customer *")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${tr(lang, "বকেয়া", "Due")}: ${formatTaka(c.dueAmount)})") },
                                    onClick = {
                                        selectedCust = c
                                        customName = c.name
                                        if (c.dueAmount > 0) amountText = c.dueAmount.toString()
                                        custExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(tr(lang, "পরিমাণ (৳) *", "Amount (৳) *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    val methods = listOf("Cash", "bKash", "Nagad", "Rocket", "Bank")
                    ExposedDropdownMenuBox(expanded = methodExpanded, onExpandedChange = { methodExpanded = !methodExpanded }) {
                        OutlinedTextField(
                            value = method,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr(lang, "পেমেন্ট মাধ্যম", "Payment Method")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
                            methods.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { method = m; methodExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(tr(lang, "নোট", "Notes")) }
                    )
                    if (error != null) Text(error!!, color = Color.Red, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        val name = (selectedCust?.name ?: customName).trim()
                        if (name.isBlank() || amt <= 0.0) {
                            error = tr(lang, "সঠিক ক্রেতা ও পরিমাণ দিন।", "Enter valid customer & amount.")
                            return@Button
                        }
                        onSaveReceipt(
                            Receipt(
                                receiptNumber = recNumber.trim(),
                                customerId = selectedCust?.id.orEmpty(),
                                customerName = name,
                                amount = amt,
                                paymentMethod = method,
                                paymentStatus = "PAID",
                                notes = notes.trim(),
                                dateMillis = System.currentTimeMillis()
                            )
                        ) { showCreateDialog = false }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text(tr(lang, "সংরক্ষণ করুন", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(tr(lang, "বাতিল", "Cancel"))
                }
            }
        )
    }
}
