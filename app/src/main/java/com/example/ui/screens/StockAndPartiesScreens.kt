package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.formatCompactTaka
import com.example.core.formatDateTime
import com.example.core.formatTaka
import com.example.core.tr
import com.example.data.model.AccountingSummary
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GreenPageHeader
import com.example.ui.components.SearchInputField
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.ExpenseRoseContainer
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.PurchaseAmber
import com.example.ui.theme.PurchaseAmberContainer
import com.example.ui.theme.SalesBlue
import com.example.ui.theme.SalesBlueContainer
import java.io.File

@Composable
fun StockManagementScreen(
    profile: BusinessProfile,
    summary: AccountingSummary,
    products: List<Product>,
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    val lang = profile.language
    var query by remember { mutableStateOf("") }
    var stockFilter by remember { mutableIntStateOf(0) } // 0: All, 1: InStock, 2: Low, 3: Out
    var confirmDelete by remember { mutableStateOf<Product?>(null) }
    var detailProduct by remember { mutableStateOf<Product?>(null) }

    val filtered = products.filter { p ->
        val matchesFilter = when (stockFilter) {
            1 -> p.stockQuantity > p.lowStockThreshold
            2 -> p.stockQuantity in 1..p.lowStockThreshold
            3 -> p.stockQuantity <= 0L
            else -> true
        }
        val matchesQuery = query.isBlank() ||
            p.name.contains(query, ignoreCase = true) ||
            p.code.contains(query, ignoreCase = true) ||
            p.category.contains(query, ignoreCase = true)
        matchesFilter && matchesQuery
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
                    title = tr(lang, "মোট পণ্য", "Total Products"),
                    value = "${products.size}",
                    subtitle = tr(lang, "আইটেম", "Items"),
                    icon = Icons.Default.Inventory2,
                    accentColor = SalesBlue,
                    containerColor = SalesBlueContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "মোট স্টক মূল্য", "Stock Value"),
                    value = formatCompactTaka(summary.totalStockValue),
                    subtitle = tr(lang, "মূল্য", "Value"),
                    icon = Icons.Default.Inventory,
                    accentColor = PrimaryGreen,
                    containerColor = LightGreen,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    title = tr(lang, "কম স্টক", "Low Stock"),
                    value = "${summary.lowStockCount}",
                    subtitle = tr(lang, "সতর্কতা", "Alert"),
                    icon = Icons.Default.Warning,
                    accentColor = PurchaseAmber,
                    containerColor = PurchaseAmberContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = tr(lang, "স্টক শেষ", "Out of Stock"),
                    value = "${summary.outOfStockCount}",
                    subtitle = "0",
                    icon = Icons.Default.Warning,
                    accentColor = ExpenseRose,
                    containerColor = ExpenseRoseContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = onAddProduct,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_product_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "+ পণ্য যোগ করুন", "+ Add Product"), fontWeight = FontWeight.Bold)
            }
        }

        item {
            SearchInputField(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr(lang, "পণ্যের নাম, কোড বা ক্যাটাগরি খুঁজুন...", "Search product name, code or category...")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filterLabels = listOf(
                    tr(lang, "সব", "All"),
                    tr(lang, "স্টকে আছে", "In Stock"),
                    tr(lang, "কম স্টক", "Low"),
                    tr(lang, "স্টক শেষ", "Out")
                )
                filterLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = stockFilter == idx,
                        onClick = { stockFilter = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Inventory2,
                    title = tr(lang, "কোনো পণ্য নেই", "No products found"),
                    subtitle = tr(lang, "পণ্য যোগ করতে উপরের বাটনে ট্যাপ করুন।", "Tap the button above to add inventory.")
                )
            }
        } else {
            items(filtered, key = { it.id }) { prod ->
                val (statusBg, statusFg, statusLabel) = when {
                    prod.stockQuantity <= 0L -> Triple(ExpenseRoseContainer, ExpenseRose, tr(lang, "স্টক শেষ", "Out of Stock"))
                    prod.stockQuantity <= prod.lowStockThreshold -> Triple(PurchaseAmberContainer, PurchaseAmber, tr(lang, "কম স্টক", "Low Stock"))
                    else -> Triple(LightGreen, PrimaryGreen, tr(lang, "স্টকে আছে", "In Stock"))
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LightGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            if (prod.imageUri.isNotBlank()) {
                                val model: Any = if (prod.imageUri.startsWith("/")) File(prod.imageUri) else Uri.parse(prod.imageUri)
                                AsyncImage(
                                    model = model,
                                    contentDescription = prod.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Inventory2, contentDescription = prod.name, tint = PrimaryGreen)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, fontWeight = FontWeight.Bold)
                            Text("${prod.code} • ${prod.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${tr(lang, "ক্রয়", "Buy")}: ${formatTaka(prod.purchasePrice)}  |  ${tr(lang, "বিক্রয়", "Sell")}: ${formatTaka(prod.sellingPrice)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = RoundedCornerShape(12.dp), color = statusBg) {
                                    Text(
                                        "$statusLabel (${prod.stockQuantity} ${prod.unit})",
                                        color = statusFg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Column {
                            IconButton(onClick = { onEditProduct(prod.id) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Product", tint = PrimaryGreen)
                            }
                            IconButton(onClick = { confirmDelete = prod }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Product", tint = ExpenseRose)
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { p ->
        ConfirmationDialog(
            title = tr(lang, "পণ্য মুছে ফেলুন?", "Delete Product?"),
            message = "${p.name} (${p.code})",
            confirmText = tr(lang, "মুছুন", "Delete"),
            cancelText = tr(lang, "বাতিল", "Cancel"),
            isDestructive = true,
            onConfirm = {
                onDeleteProduct(p.id)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null }
        )
    }

    detailProduct?.let { p ->
        AlertDialog(
            onDismissRequest = { detailProduct = null },
            title = { Text(p.name, fontWeight = FontWeight.Bold) },
            text = { Text("${p.code} • ${p.category}\n${p.description}") },
            confirmButton = { TextButton(onClick = { detailProduct = null }) { Text("OK") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    profile: BusinessProfile,
    existingProduct: Product?,
    nextCodeSuggestion: String,
    onNavigateToAiStudio: () -> Unit,
    onSave: (Product, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name.orEmpty()) }
    var code by remember(existingProduct) { mutableStateOf(existingProduct?.code ?: nextCodeSuggestion) }
    var category by remember(existingProduct) { mutableStateOf(existingProduct?.category ?: profile.categories.firstOrNull().orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var purchasePrice by remember(existingProduct) { mutableStateOf(existingProduct?.purchasePrice?.toString().orEmpty()) }
    var sellingPrice by remember(existingProduct) { mutableStateOf(existingProduct?.sellingPrice?.toString().orEmpty()) }
    var stockQty by remember(existingProduct) { mutableStateOf(existingProduct?.stockQuantity?.toString().orEmpty()) }
    var lowStock by remember(existingProduct) { mutableStateOf(existingProduct?.lowStockThreshold?.toString() ?: "5") }
    var unit by remember(existingProduct) { mutableStateOf(existingProduct?.unit ?: "পিস") }
    var description by remember(existingProduct) { mutableStateOf(existingProduct?.description.orEmpty()) }
    var imageUri by remember(existingProduct) { mutableStateOf(existingProduct?.imageUri.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    Scaffold(
        topBar = {
            GreenPageHeader(
                title = if (existingProduct == null) tr(lang, "পণ্য যোগ করুন", "Add Product") else tr(lang, "পণ্য সম্পাদনা", "Edit Product"),
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Button(
                    onClick = {
                        val sell = sellingPrice.toDoubleOrNull()
                        val buy = purchasePrice.toDoubleOrNull() ?: 0.0
                        val stock = stockQty.toLongOrNull()
                        if (name.isBlank() || code.isBlank() || category.isBlank() || sell == null || sell < 0 || stock == null || stock < 0) {
                            errorMsg = tr(lang, "তারকা (*) চিহ্নিত সকল সঠিক তথ্য পূরণ করুন।", "Please fill all required (*) fields accurately.")
                            return@Button
                        }
                        onSave(
                            Product(
                                id = existingProduct?.id.orEmpty(),
                                name = name.trim(),
                                code = code.trim(),
                                category = category.trim(),
                                purchasePrice = buy.coerceAtLeast(0.0),
                                sellingPrice = sell,
                                stockQuantity = stock,
                                lowStockThreshold = (lowStock.toLongOrNull() ?: 5L).coerceAtLeast(0L),
                                unit = unit.ifBlank { "পিস" },
                                description = description.trim(),
                                imageUri = imageUri
                            ),
                            onBack
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(54.dp)
                        .testTag("save_product_button")
                ) {
                    Text(tr(lang, "সংরক্ষণ করুন", "Save Product"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr(lang, "পণ্যের নাম *", "Product Name *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("product_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(tr(lang, "কোড *", "Code *")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("product_code_input")
                )
                OutlinedButton(
                    onClick = { code = nextCodeSuggestion },
                    modifier = Modifier.height(54.dp)
                ) {
                    Text(tr(lang, "স্বয়ংক্রিয়", "Auto"))
                }
            }

            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = !catExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(tr(lang, "ক্যাটাগরি *", "Category *")) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    profile.categories.forEach { cat ->
                        DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; catExpanded = false })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it },
                    label = { Text(tr(lang, "ক্রয় মূল্য (৳)", "Purchase Price (৳)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it },
                    label = { Text(tr(lang, "বিক্রয় মূল্য *", "Selling Price *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("product_sell_price_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = stockQty,
                    onValueChange = { stockQty = it },
                    label = { Text(tr(lang, "স্টক পরিমাণ *", "Stock Quantity *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("product_stock_input")
                )
                OutlinedTextField(
                    value = lowStock,
                    onValueChange = { lowStock = it },
                    label = { Text(tr(lang, "সতর্কতা স্তর", "Low Alert")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(tr(lang, "একক", "Unit")) },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(tr(lang, "বিবরণ (ঐচ্ছিক)", "Description (Optional)")) },
                modifier = Modifier.fillMaxWidth()
            )

            Text(tr(lang, "পণ্যের ছবি (ঐচ্ছিক)", "Product Image (Optional)"), fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "ছবি আপলোড", "Upload Photo"))
                }
                OutlinedButton(
                    onClick = onNavigateToAiStudio,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "AI ছবি তৈরি", "AI Studio"))
                }
            }

            if (imageUri.isNotBlank()) {
                val model: Any = if (imageUri.startsWith("/")) File(imageUri) else Uri.parse(imageUri)
                AsyncImage(
                    model = model,
                    contentDescription = "Selected Product Image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesManagementScreen(
    profile: BusinessProfile,
    suppliers: List<Party>,
    customers: List<Party>,
    sales: List<InvoiceDocument>,
    purchases: List<InvoiceDocument>,
    onSaveParty: (Boolean, Party, () -> Unit) -> Unit,
    onDeleteParty: (Boolean, String) -> Unit
) {
    val context = LocalContext.current
    val lang = profile.language
    var tabIdx by remember { mutableIntStateOf(0) } // 0: Customers, 1: Suppliers
    var query by remember { mutableStateOf("") }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var historyParty by remember { mutableStateOf<Party?>(null) }
    var deleteTarget by remember { mutableStateOf<Party?>(null) }

    val isCustomerTab = tabIdx == 0
    val activeList = (if (isCustomerTab) customers else suppliers).filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true) || it.phone.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PrimaryTabRow(selectedTabIndex = tabIdx) {
                Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr(lang, "ক্রেতা (${customers.size})", "Customers (${customers.size})")) })
                Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr(lang, "সরবরাহকারী (${suppliers.size})", "Suppliers (${suppliers.size})")) })
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { editingParty = null; showEditDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isCustomerTab) tr(lang, "+ নতুন ক্রেতা যোগ করুন", "+ Add Customer")
                    else tr(lang, "+ নতুন সরবরাহকারী যোগ করুন", "+ Add Supplier"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SearchInputField(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr(lang, "নাম বা মোবাইল নম্বর খুঁজুন...", "Search name or phone...")
            )
        }

        if (activeList.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.People,
                    title = tr(lang, "কোনো তালিকা নেই", "No records found"),
                    subtitle = tr(lang, "নতুন নাম ও নম্বর যোগ করুন।", "Add a new contact to manage dues.")
                )
            }
        } else {
            items(activeList, key = { it.id }) { party ->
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
                                Text(party.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                if (party.phone.isNotBlank()) Text(party.phone, style = MaterialTheme.typography.bodySmall)
                                if (party.address.isNotBlank()) Text(party.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${if (isCustomerTab) tr(lang, "বকেয়া", "Due") else tr(lang, "দেনা", "Payable")}: ${formatTaka(party.dueAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (party.dueAmount > 0) ExpenseRose else PrimaryGreen
                                )
                                Text(
                                    "${tr(lang, "মোট", "Total")}: ${formatTaka(party.totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (party.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${party.phone}")))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${party.phone}")))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Message, contentDescription = "SMS", modifier = Modifier.size(16.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = { historyParty = party },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.History, contentDescription = "History", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { editingParty = party; showEditDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = PrimaryGreen)
                            }
                            IconButton(onClick = { deleteTarget = party }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRose)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember(editingParty) { mutableStateOf(editingParty?.name.orEmpty()) }
        var phone by remember(editingParty) { mutableStateOf(editingParty?.phone.orEmpty()) }
        var address by remember(editingParty) { mutableStateOf(editingParty?.address.orEmpty()) }
        var notes by remember(editingParty) { mutableStateOf(editingParty?.notes.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (editingParty == null) tr(lang, "নতুন যোগ করুন", "Add New") else tr(lang, "সম্পাদনা", "Edit")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "নাম *", "Name *")) }, singleLine = true)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(tr(lang, "মোবাইল নম্বর", "Phone")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr(lang, "ঠিকানা", "Address")) })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr(lang, "নোট", "Notes")) })
                    if (err != null) Text(err!!, color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            err = tr(lang, "নাম আবশ্যক", "Name is required")
                            return@Button
                        }
                        val payload = (editingParty ?: Party()).copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            notes = notes.trim()
                        )
                        onSaveParty(isCustomerTab, payload) { showEditDialog = false }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text(tr(lang, "সংরক্ষণ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }

    historyParty?.let { p ->
        val txList = (if (isCustomerTab) sales else purchases).filter { it.partyId == p.id || it.partyName == p.name }
        AlertDialog(
            onDismissRequest = { historyParty = null },
            title = { Text("${p.name} — ${tr(lang, "লেনদেনের ইতিহাস", "Transaction History")}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (txList.isEmpty()) {
                        Text(tr(lang, "কোনো লেনদেন পাওয়া যায়নি।", "No transactions yet."))
                    } else {
                        txList.take(12).forEach { tx ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(tx.invoiceNumber, fontWeight = FontWeight.Bold)
                                    Text(formatDateTime(tx.dateMillis, lang), style = MaterialTheme.typography.labelSmall)
                                }
                                Text(formatTaka(tx.grandTotal), fontWeight = FontWeight.Bold, color = PrimaryGreen)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyParty = null }) { Text(tr(lang, "বন্ধ করুন", "Close")) }
            }
        )
    }

    deleteTarget?.let { p ->
        ConfirmationDialog(
            title = tr(lang, "মুছে ফেলতে চান?", "Delete Contact?"),
            message = p.name,
            confirmText = tr(lang, "মুছুন", "Delete"),
            cancelText = tr(lang, "বাতিল", "Cancel"),
            isDestructive = true,
            onConfirm = {
                onDeleteParty(isCustomerTab, p.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
