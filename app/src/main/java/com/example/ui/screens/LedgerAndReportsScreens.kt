package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.PrintAndExportUtils
import com.example.core.formatCompactTaka
import com.example.core.formatDateTime
import com.example.core.formatTaka
import com.example.core.matchesDateFilter
import com.example.core.tr
import com.example.data.model.AccountingSummary
import com.example.data.model.BusinessProfile
import com.example.data.model.DateFilter
import com.example.data.model.InvoiceDocument
import com.example.data.model.LedgerEntry
import com.example.data.model.Product
import com.example.data.model.Receipt
import com.example.data.repository.HisabBackupHelper
import com.example.ui.components.DateFilterChipsRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.ExpenseRoseContainer
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.PurchaseAmber
import com.example.ui.theme.PurchaseAmberContainer
import com.example.ui.theme.SalesBlue
import com.example.ui.theme.SalesBlueContainer
import com.example.ui.theme.SecondaryGreen
import java.util.Calendar
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerManagementScreen(
    profile: BusinessProfile,
    summary: AccountingSummary,
    entries: List<LedgerEntry>,
    onSaveEntry: (LedgerEntry, () -> Unit) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val lang = profile.language
    var tabIdx by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        tr(lang, "সকল লেজার", "All Ledger"),
        tr(lang, "আয়", "Income"),
        tr(lang, "ব্যয়", "Expense"),
        tr(lang, "বকেয়া/পেমেন্ট", "Due / Payment")
    )

    val filtered = entries.filter { e ->
        val matchesTab = when (tabIdx) {
            1 -> e.entryType == "INCOME"
            2 -> e.entryType == "EXPENSE"
            3 -> e.entryType in listOf("RECEIVABLE", "PAYABLE", "PAYMENT_IN", "PAYMENT_OUT")
            else -> true
        }
        val matchesQuery = query.isBlank() ||
            e.accountName.contains(query, ignoreCase = true) ||
            e.partyName.contains(query, ignoreCase = true) ||
            e.description.contains(query, ignoreCase = true)
        matchesTab && matchesQuery && matchesDateFilter(e.dateMillis, dateFilter)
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
                    title = tr(lang, "মোট পাওনা", "Total Receivable"),
                    value = formatCompactTaka(summary.totalReceivable),
                    subtitle = "+",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = PrimaryGreen,
                    containerColor = LightGreen,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "মোট দেনা", "Total Payable"),
                    value = formatCompactTaka(summary.totalPayable),
                    subtitle = "-",
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    accentColor = PurchaseAmber,
                    containerColor = PurchaseAmberContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = tr(lang, "মোট এন্ট্রি", "Total Entries"),
                    value = "${entries.size}",
                    subtitle = tr(lang, "হিসাব", "Ledger"),
                    icon = Icons.Default.AccountBalance,
                    accentColor = SalesBlue,
                    containerColor = SalesBlueContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "মোট ব্যয়", "Total Expenses"),
                    value = formatCompactTaka(summary.totalExpenses),
                    subtitle = tr(lang, "খরচ", "Expense"),
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    accentColor = ExpenseRose,
                    containerColor = ExpenseRoseContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_ledger_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "+ নতুন লেজার এন্ট্রি", "+ Add Ledger Entry"), fontWeight = FontWeight.Bold)
            }
        }

        item {
            PrimaryScrollableTabRow(selectedTabIndex = tabIdx, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIdx == idx,
                        onClick = { tabIdx = idx },
                        text = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SearchInputField(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr(lang, "হিসাব, পক্ষ বা বিবরণ খুঁজুন...", "Search ledger, party or description...")
            )
            Spacer(modifier = Modifier.height(8.dp))
            DateFilterChipsRow(selected = dateFilter, lang = lang, onSelect = { dateFilter = it })
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Book,
                    title = tr(lang, "কোনো লেজার এন্ট্রি নেই", "No ledger entries"),
                    subtitle = tr(lang, "দৈনিক আয়, ব্যয় বা বকেয়ার হিসাব যোগ করুন।", "Add income, expense or due entries.")
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val isPositive = entry.entryType in listOf("INCOME", "PAYMENT_IN", "RECEIVABLE")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.accountName, fontWeight = FontWeight.Bold)
                            Text("${entry.partyName} • ${entry.entryType}", style = MaterialTheme.typography.bodySmall)
                            if (entry.description.isNotBlank()) {
                                Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatDateTime(entry.dateMillis, lang), style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatTaka(entry.amount),
                                fontWeight = FontWeight.Bold,
                                color = if (isPositive) PrimaryGreen else ExpenseRose
                            )
                            StatusBadge(status = entry.paymentStatus, lang = lang)
                        }
                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRose)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var entryType by remember { mutableStateOf("EXPENSE") }
        var typeExpanded by remember { mutableStateOf(false) }
        var accountName by remember { mutableStateOf("") }
        var partyName by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("Cash") }
        var error by remember { mutableStateOf<String?>(null) }

        val entryTypes = listOf("EXPENSE", "INCOME", "RECEIVABLE", "PAYABLE", "PAYMENT_IN", "PAYMENT_OUT")
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(lang, "নতুন লেজার এন্ট্রি", "New Ledger Entry"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                        OutlinedTextField(
                            value = entryType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr(lang, "ধরন", "Entry Type")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            entryTypes.forEach { t ->
                                DropdownMenuItem(text = { Text(t) }, onClick = { entryType = t; typeExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = accountName,
                        onValueChange = { accountName = it },
                        label = { Text(tr(lang, "হিসাবের নাম (যেমন: দোকান ভাড়া) *", "Account Name *")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text(tr(lang, "পক্ষের নাম *", "Party Name *")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(tr(lang, "পরিমাণ (৳) *", "Amount (৳) *")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = method,
                        onValueChange = { method = it },
                        label = { Text(tr(lang, "পেমেন্ট মাধ্যম", "Payment Method")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(tr(lang, "বিবরণ", "Description")) }
                    )
                    if (error != null) Text(error!!, color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: -1.0
                        if (accountName.isBlank() || partyName.isBlank() || amt < 0.0) {
                            error = tr(lang, "সকল আবশ্যক তথ্য দিন।", "Fill all required fields.")
                            return@Button
                        }
                        onSaveEntry(
                            LedgerEntry(
                                entryType = entryType,
                                accountName = accountName.trim(),
                                partyName = partyName.trim(),
                                description = description.trim(),
                                amount = amt,
                                paymentMethod = method.ifBlank { "Cash" },
                                paymentStatus = if (entryType in listOf("RECEIVABLE", "PAYABLE")) "DUE" else "PAID",
                                dateMillis = System.currentTimeMillis()
                            )
                        ) { showAddDialog = false }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text(tr(lang, "সংরক্ষণ করুন", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsAnalyticsScreen(
    profile: BusinessProfile,
    summary: AccountingSummary,
    sales: List<InvoiceDocument>,
    purchases: List<InvoiceDocument>,
    receipts: List<Receipt>,
    products: List<Product>,
    ledgerEntries: List<LedgerEntry>
) {
    val context = LocalContext.current
    val lang = profile.language
    var tabIdx by remember { mutableIntStateOf(0) }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }

    val filteredSales = sales.filter { matchesDateFilter(it.dateMillis, dateFilter) }
    val filteredPurchases = purchases.filter { matchesDateFilter(it.dateMillis, dateFilter) }
    val filteredExpenses = ledgerEntries.filter { it.entryType == "EXPENSE" && matchesDateFilter(it.dateMillis, dateFilter) }

    val totalSales = filteredSales.sumOf { it.grandTotal }
    val totalPurchase = filteredPurchases.sumOf { it.grandTotal }
    val totalCogs = filteredSales.sumOf { it.totalCost }
    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val grossProfit = totalSales - totalCogs
    val netProfit = grossProfit - totalExpenses

    val tabs = listOf(
        tr(lang, "সারসংক্ষেপ", "Summary"),
        tr(lang, "বিক্রয়", "Sales"),
        tr(lang, "ক্রয়", "Purchase"),
        tr(lang, "লাভ-ক্ষতি", "Profit & Loss")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PrimaryScrollableTabRow(selectedTabIndex = tabIdx, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, t -> Tab(selected = tabIdx == idx, onClick = { tabIdx = idx }, text = { Text(t) }) }
            }
            Spacer(modifier = Modifier.height(8.dp))
            DateFilterChipsRow(selected = dateFilter, lang = lang, onSelect = { dateFilter = it })
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = tr(lang, "মোট বিক্রয়", "Total Sales"),
                    value = formatCompactTaka(totalSales),
                    subtitle = "${filteredSales.size}",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = SalesBlue,
                    containerColor = SalesBlueContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "মোট ক্রয়", "Total Purchase"),
                    value = formatCompactTaka(totalPurchase),
                    subtitle = "${filteredPurchases.size}",
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    accentColor = PurchaseAmber,
                    containerColor = PurchaseAmberContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = tr(lang, "মোট ব্যয়", "Total Expenses"),
                    value = formatCompactTaka(totalExpenses),
                    subtitle = "${filteredExpenses.size}",
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    accentColor = ExpenseRose,
                    containerColor = ExpenseRoseContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "নিট লাভ", "Net Profit"),
                    value = formatCompactTaka(netProfit),
                    subtitle = "COGS",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = if (netProfit >= 0) PrimaryGreen else ExpenseRose,
                    containerColor = if (netProfit >= 0) LightGreen else ExpenseRoseContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Profit & Loss breakdown
        if (tabIdx == 3 || tabIdx == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(lang, "লাভ-ক্ষতি হিসাব (COGS ভিত্তিক)", "Profit & Loss Statement (COGS)"), fontWeight = FontWeight.Bold)
                        ReportRow(tr(lang, "বিক্রয় আয়", "Sales Revenue"), formatTaka(totalSales))
                        ReportRow(tr(lang, "বিক্রিত পণ্যের ক্রয়মূল্য (COGS)", "Cost of Goods Sold"), "-${formatTaka(totalCogs)}")
                        ReportRow(tr(lang, "মোট লাভ (Gross Profit)", "Gross Profit"), formatTaka(grossProfit), PrimaryGreen)
                        ReportRow(tr(lang, "ব্যবসায়িক ব্যয়", "Business Expenses"), "-${formatTaka(totalExpenses)}")
                        ReportRow(tr(lang, "নিট লাভ (Net Profit)", "Net Profit"), formatTaka(netProfit), if (netProfit >= 0) PrimaryGreen else ExpenseRose)
                    }
                }
            }
        }

        // Real Canvas Charts derived from stored transactions
        item {
            val monthlyStats = remember(sales, purchases) { computeLast6MonthsStats(sales, purchases) }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(tr(lang, "মাসিক বিক্রয় বনাম ক্রয় (গত ৬ মাস)", "Monthly Sales vs Purchase (6 Months)"), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    SalesVsPurchaseBarChart(stats = monthlyStats)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(PrimaryGreen, tr(lang, "বিক্রয়", "Sales"))
                        LegendDot(PurchaseAmber, tr(lang, "ক্রয়", "Purchase"))
                    }
                }
            }
        }

        item {
            val monthlyProfit = remember(sales, ledgerEntries) { computeLast6MonthsProfit(sales, ledgerEntries) }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(tr(lang, "লাভের প্রবণতা (Profit Trend)", "Profit Trend"), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    ProfitLineChart(values = monthlyProfit.map { it.second })
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        monthlyProfit.forEach { (label, _) ->
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Top Selling Products & Category Sales
        item {
            val topProducts = remember(filteredSales) {
                filteredSales.flatMap { it.items }
                    .groupBy { it.productName }
                    .mapValues { (_, items) -> items.sumOf { it.lineTotal } }
                    .entries.sortedByDescending { it.value }.take(5)
            }
            val categorySales = remember(filteredSales, products) {
                val productCatMap = products.associate { it.id to it.category }
                filteredSales.flatMap { it.items }
                    .groupBy { productCatMap[it.productId] ?: tr(lang, "অন্যান্য", "Other") }
                    .mapValues { (_, items) -> items.sumOf { it.lineTotal } }
                    .entries.sortedByDescending { it.value }.take(5)
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(lang, "সর্বাধিক বিক্রিত পণ্য", "Top Selling Products"), fontWeight = FontWeight.Bold)
                    if (topProducts.isEmpty()) {
                        Text(tr(lang, "পর্যাপ্ত বিক্রয় তথ্য নেই।", "No sales data yet."), style = MaterialTheme.typography.bodySmall)
                    } else {
                        val maxVal = topProducts.maxOf { it.value }.coerceAtLeast(1.0)
                        topProducts.forEach { (name, amt) ->
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall)
                                    Text(formatTaka(amt), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((amt / maxVal).toFloat().coerceIn(0.08f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(SecondaryGreen)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(tr(lang, "ক্যাটাগরি অনুযায়ী বিক্রয়", "Category Sales"), fontWeight = FontWeight.Bold)
                    if (categorySales.isEmpty()) {
                        Text(tr(lang, "ক্যাটাগরি তথ্য নেই।", "No category sales yet."), style = MaterialTheme.typography.bodySmall)
                    } else {
                        categorySales.forEach { (cat, amt) ->
                            ReportRow(cat, formatTaka(amt))
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val csv = HisabBackupHelper.exportReportCsv(filteredSales, filteredPurchases, receipts, ledgerEntries)
                        PrintAndExportUtils.shareTextFile(context, "hisab_report.csv", "text/csv", csv, "Export Report CSV")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "CSV এক্সপোর্ট", "Export CSV"))
                }
                Button(
                    onClick = {
                        val html = """
                            <html><body style="font-family:sans-serif;padding:24px;">
                            <h2 style="color:#087A3F;">${profile.businessName} — Report</h2>
                            <p>Sales: ${formatTaka(totalSales)} | Purchase: ${formatTaka(totalPurchase)}</p>
                            <p>COGS: ${formatTaka(totalCogs)} | Gross Profit: ${formatTaka(grossProfit)}</p>
                            <p>Expenses: ${formatTaka(totalExpenses)} | Net Profit: ${formatTaka(netProfit)}</p>
                            </body></html>
                        """.trimIndent()
                        PrintAndExportUtils.printHtmlDocument(context, "Hisab_Report", html)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "রিপোর্ট প্রিন্ট", "Print Report"))
                }
            }
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SalesVsPurchaseBarChart(stats: List<Triple<String, Double, Double>>) {
    val maxVal = max(1.0, stats.maxOfOrNull { max(it.second, it.third) } ?: 1.0)
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val groupWidth = size.width / stats.size.coerceAtLeast(1)
            val barWidth = groupWidth * 0.28f
            stats.forEachIndexed { idx, (_, sVal, pVal) ->
                val xCenter = idx * groupWidth + groupWidth / 2f
                val sH = ((sVal / maxVal) * size.height * 0.9f).toFloat()
                val pH = ((pVal / maxVal) * size.height * 0.9f).toFloat()
                drawRect(
                    color = PrimaryGreen,
                    topLeft = Offset(xCenter - barWidth - 3f, size.height - sH),
                    size = Size(barWidth, sH)
                )
                drawRect(
                    color = PurchaseAmber,
                    topLeft = Offset(xCenter + 3f, size.height - pH),
                    size = Size(barWidth, pH)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            stats.forEach { Text(it.first, style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun ProfitLineChart(values: List<Double>) {
    val maxVal = values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val minVal = values.minOrNull()?.coerceAtMost(0.0) ?: 0.0
    val span = (maxVal - minVal).coerceAtLeast(1.0)
    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
        if (values.size < 2) return@Canvas
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - (((v - minVal) / span) * size.height * 0.85f).toFloat() - 8f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = PrimaryGreen, radius = 6f, center = Offset(x, y))
        }
        drawPath(path = path, color = SecondaryGreen, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
}

private fun computeLast6MonthsStats(
    sales: List<InvoiceDocument>,
    purchases: List<InvoiceDocument>
): List<Triple<String, Double, Double>> {
    val result = mutableListOf<Triple<String, Double, Double>>()
    val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val cal = Calendar.getInstance()
    for (offset in 5 downTo 0) {
        val c = Calendar.getInstance().apply {
            timeInMillis = cal.timeInMillis
            add(Calendar.MONTH, -offset)
        }
        val m = c.get(Calendar.MONTH)
        val y = c.get(Calendar.YEAR)
        val sSum = sales.filter {
            val ic = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            ic.get(Calendar.MONTH) == m && ic.get(Calendar.YEAR) == y
        }.sumOf { it.grandTotal }
        val pSum = purchases.filter {
            val ic = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            ic.get(Calendar.MONTH) == m && ic.get(Calendar.YEAR) == y
        }.sumOf { it.grandTotal }
        result.add(Triple(monthNames[m], sSum, pSum))
    }
    return result
}

private fun computeLast6MonthsProfit(
    sales: List<InvoiceDocument>,
    ledger: List<LedgerEntry>
): List<Pair<String, Double>> {
    val result = mutableListOf<Pair<String, Double>>()
    val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val cal = Calendar.getInstance()
    for (offset in 5 downTo 0) {
        val c = Calendar.getInstance().apply {
            timeInMillis = cal.timeInMillis
            add(Calendar.MONTH, -offset)
        }
        val m = c.get(Calendar.MONTH)
        val y = c.get(Calendar.YEAR)
        val gross = sales.filter {
            val ic = Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            ic.get(Calendar.MONTH) == m && ic.get(Calendar.YEAR) == y
        }.sumOf { it.grandTotal - it.totalCost }
        val exp = ledger.filter {
            it.entryType == "EXPENSE" && Calendar.getInstance().apply { timeInMillis = it.dateMillis }.let { ic ->
                ic.get(Calendar.MONTH) == m && ic.get(Calendar.YEAR) == y
            }
        }.sumOf { it.amount }
        result.add(monthNames[m] to (gross - exp))
    }
    return result
}
