package com.example.ui.screens

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.PrintAndExportUtils
import com.example.core.formatDateTime
import com.example.core.tr
import com.example.data.model.AppNotification
import com.example.data.model.BusinessProfile
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.repository.HisabBackupHelper
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen

@Composable
fun BusinessSettingsScreen(
    profile: BusinessProfile,
    products: List<Product>,
    customers: List<Party>,
    suppliers: List<Party>,
    ledgerEntries: List<LedgerEntry>,
    onSaveProfile: (BusinessProfile) -> Unit,
    onRestoreJson: (String) -> Unit,
    onResetAllData: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val lang = profile.language
    var bizName by remember(profile) { mutableStateOf(profile.businessName) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var bizType by remember(profile) { mutableStateOf(profile.businessType) }
    var logoUri by remember(profile) { mutableStateOf(profile.logoUri) }
    var pinCode by remember(profile) { mutableStateOf(profile.pinCode) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            logoUri = uri.toString()
            onSaveProfile(profile.copy(logoUri = logoUri))
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onRestoreJson(content)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(LightGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            if (logoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(logoUri),
                                    contentDescription = "Business Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(painter = painterResource(R.drawable.ic_hisab_logo), contentDescription = "Logo", modifier = Modifier.size(48.dp))
                            }
                        }
                        OutlinedButton(onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "লোগো পরিবর্তন", "Change Logo"))
                        }
                    }

                    OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text(tr(lang, "ব্যবসার নাম", "Business Name")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text(tr(lang, "মালিকের নাম", "Owner Name")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr(lang, "ফোন নম্বর", "Phone")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr(lang, "ঠিকানা", "Address")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bizType, onValueChange = { bizType = it }, label = { Text(tr(lang, "ব্যবসার ধরন", "Business Type")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = "BDT (৳)", onValueChange = {}, readOnly = true, label = { Text(tr(lang, "মুদ্রা", "Currency")) }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            onSaveProfile(
                                profile.copy(
                                    businessName = bizName.trim().ifBlank { profile.businessName },
                                    ownerName = ownerName.trim().ifBlank { profile.ownerName },
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    businessType = bizType.trim(),
                                    logoUri = logoUri
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_button")
                    ) {
                        Text(tr(lang, "সেটিংস সংরক্ষণ করুন", "Save Settings"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "ডার্ক মোড (Dark Mode)", "Dark Mode"))
                        Switch(
                            checked = profile.darkMode,
                            onCheckedChange = { onSaveProfile(profile.copy(darkMode = it)) }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "ভাষা: বাংলা / English", "Language: বাংলা / English"))
                        Switch(
                            checked = profile.language == "en",
                            onCheckedChange = { isEn ->
                                onSaveProfile(profile.copy(language = if (isEn) "en" else "bn"))
                            }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "পিন লক নিরাপত্তা", "PIN Lock"))
                        Switch(
                            checked = profile.pinEnabled,
                            onCheckedChange = { enable ->
                                if (enable && profile.pinCode.isBlank()) {
                                    showPinDialog = true
                                } else {
                                    onSaveProfile(profile.copy(pinEnabled = enable))
                                }
                            }
                        )
                    }
                    if (profile.pinEnabled) {
                        OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "পিন পরিবর্তন করুন", "Change PIN"))
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(lang, "ব্যাকআপ ও ডাটা ম্যানেজমেন্ট", "Backup & Data"), fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            val json = HisabBackupHelper.exportToJson(profile, products, customers, suppliers, ledgerEntries)
                            PrintAndExportUtils.shareTextFile(context, "hisab_pro_backup.json", "application/json", json, "Export Backup JSON")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(lang, "JSON ব্যাকআপ এক্সপোর্ট", "Export JSON Backup"))
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(lang, "ব্যাকআপ রিস্টোর করুন", "Restore Backup"))
                    }
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = ExpenseRose)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(lang, "সব ডাটা রিসেট করুন", "Reset All Data"), color = ExpenseRose)
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onNavigate(Routes.ABOUT) }, modifier = Modifier.weight(1f)) {
                            Text(tr(lang, "অ্যাপ সম্পর্কে", "About App"))
                        }
                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRose),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr(lang, "লগআউট", "Logout"))
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(tr(lang, "৪-৬ সংখ্যার পিন সেট করুন", "Set 4-6 Digit PIN")) },
            text = {
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                    label = { Text(tr(lang, "নতুন পিন", "New PIN")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinCode.length >= 4) {
                            onSaveProfile(profile.copy(pinEnabled = true, pinCode = pinCode))
                            showPinDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text(tr(lang, "সেট করুন", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }

    if (showResetDialog) {
        ConfirmationDialog(
            title = tr(lang, "সব ডাটা মুছে ফেলবেন?", "Reset All Business Data?"),
            message = tr(lang, "সকল পণ্য, বিক্রয়, ক্রয় ও লেজার মুছে যাবে। এই কাজ আর ফিরিয়ে আনা যাবে না।", "All products, invoices and ledger entries will be permanently deleted."),
            confirmText = tr(lang, "হ্যাঁ, মুছুন", "Reset"),
            cancelText = tr(lang, "বাতিল", "Cancel"),
            isDestructive = true,
            onConfirm = {
                onResetAllData()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
fun AccountScreen(
    profile: BusinessProfile,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val lang = profile.language
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = PrimaryGreen)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.logoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(profile.logoUri),
                                contentDescription = "Owner Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(34.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.businessName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(profile.ownerName, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                        if (profile.email.isNotBlank()) Text(profile.email, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.2f)) {
                            Text(
                                text = "${profile.subscriptionTier} ${tr(lang, "সদস্যতা", "Plan")}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        val menuItems = listOf(
            AccountMenuSpec(tr(lang, "আমার তথ্য ও ব্যবসা প্রোফাইল", "My Info & Business Profile"), Icons.Default.Person, R.drawable.img_logo_account_1797271406895, Routes.SETTINGS),
            AccountMenuSpec(tr(lang, "নিরাপত্তা ও ভাষা", "Security & Language"), Icons.Default.Lock, R.drawable.img_logo_settings_1797271425184, Routes.SETTINGS),
            AccountMenuSpec(tr(lang, "অ্যাপ সেটিংস ও ব্যাকআপ", "App Settings & Backup"), Icons.Default.Settings, R.drawable.img_logo_settings_1797271425184, Routes.SETTINGS),
            AccountMenuSpec(tr(lang, "প্রিমিয়াম প্ল্যান", "Premium Plans"), Icons.Default.WorkspacePremium, R.drawable.img_logo_premium_1797271425563, Routes.PREMIUM),
            AccountMenuSpec(tr(lang, "সহায়তা ও সাপোর্ট", "Help & Support"), Icons.AutoMirrored.Filled.Help, R.drawable.ic_hisab_logo, Routes.HELP),
            AccountMenuSpec(tr(lang, "অ্যাপ সম্পর্কে", "About App"), Icons.Default.Info, R.drawable.ic_hisab_logo, Routes.ABOUT)
        )

        items(menuItems) { item ->
            AccountMenuRow(
                title = item.title,
                icon = item.icon,
                logoRes = item.logoRes,
                onClick = { onNavigate(item.route) }
            )
        }

        item {
            AccountMenuRow(
                title = tr(lang, "লগআউট", "Logout"),
                icon = Icons.AutoMirrored.Filled.Logout,
                tint = ExpenseRose,
                onClick = onLogout
            )
        }
    }
}

private data class AccountMenuSpec(
    val title: String,
    val icon: ImageVector,
    @DrawableRes val logoRes: Int,
    val route: String
)

@Composable
private fun AccountMenuRow(
    title: String,
    icon: ImageVector,
    @DrawableRes logoRes: Int? = null,
    tint: Color = PrimaryGreen,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (logoRes != null) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Icon(icon, contentDescription = title, tint = tint)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, fontWeight = FontWeight.SemiBold, color = if (tint == ExpenseRose) ExpenseRose else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    lang: String,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDelete: (String) -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr(lang, "সব", "All"),
        tr(lang, "লেনদেন", "Transactions"),
        tr(lang, "সিস্টেম", "System"),
        tr(lang, "অফার", "Offers")
    )
    val filtered = notifications.filter { n ->
        when (tabIdx) {
            1 -> n.category == "TRANSACTIONS"
            2 -> n.category == "SYSTEM"
            3 -> n.category == "OFFERS"
            else -> true
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr(lang, "অপঠিত: ${notifications.count { !it.read }}", "Unread: ${notifications.count { !it.read }}"), fontWeight = FontWeight.Bold)
            TextButton(onClick = onMarkAllRead) {
                Icon(Icons.Default.DoneAll, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr(lang, "সব পঠিত করুন", "Mark all read"))
            }
        }
        PrimaryTabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { i, t -> Tab(selected = tabIdx == i, onClick = { tabIdx = i }, text = { Text(t) }) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Notifications,
                        title = tr(lang, "কোনো নোটিফিকেশন নেই", "No notifications"),
                        subtitle = tr(lang, "নতুন লেনদেন বা স্টক সতর্কতা এখানে দেখা যাবে।", "Transaction and stock alerts will appear here.")
                    )
                }
            } else {
                items(filtered, key = { it.id }) { n ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onMarkRead(n.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (n.read) MaterialTheme.colorScheme.surface else LightGreen
                        )
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, fontWeight = FontWeight.Bold, color = if (n.read) MaterialTheme.colorScheme.onSurface else DarkGreen)
                                Text(n.message, style = MaterialTheme.typography.bodySmall)
                                Text(formatDateTime(n.dateMillis, lang), style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onDelete(n.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumScreen(lang: String) {
    var selectedPlanName by remember { mutableStateOf<String?>(null) }

    val plans = listOf(
        Triple("Basic Premium", "৳199 / মাস", listOf("উন্নত মাসিক রিপোর্ট", "ক্লাউড JSON ব্যাকআপ", "অগ্রাধিকার ইমেইল সাপোর্ট")),
        Triple("Professional", "৳499 / মাস", listOf("সব Basic সুবিধা", "AI ব্যবসা বিশ্লেষণ", "AI প্রোমো ছবি ও ভিডিও স্টুডিও")),
        Triple("Unlimited", "৳999 / মাস", listOf("সব Professional সুবিধা", "একাধিক ব্রাঞ্চ ও অসীম ইনভয়েস", "ডেডিকেটেড প্রিমিয়াম সাপোর্ট"))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                tr(lang, "আপনার ব্যবসার জন্য সেরা প্ল্যান", "Choose Your Business Plan"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                tr(lang, "দ্রষ্টব্য: পেমেন্ট গেটওয়ে কনফিগার না থাকায় বর্তমানে ডেমো প্রিভিউ মোড সক্রিয় রয়েছে।", "Note: Payment gateway is in Demo Preview Mode."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(plans) { (name, price, features) ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        Text(price, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    features.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(f, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(
                        onClick = { selectedPlanName = "$name ($price)" },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(lang, "ডেমো প্রিভিউ দেখুন", "Demo Checkout"))
                    }
                }
            }
        }
    }

    selectedPlanName?.let { plan ->
        AlertDialog(
            onDismissRequest = { selectedPlanName = null },
            title = { Text(tr(lang, "ডেমো পেমেন্ট মোড", "Demo Payment Mode")) },
            text = {
                Text(
                    tr(
                        lang,
                        "$plan নির্বাচন করা হয়েছে। কোনো প্রকৃত পেমেন্ট সম্পন্ন হয়নি—পেমেন্ট গেটওয়ে যুক্ত করলে সরাসরি সাবস্ক্রিপশন চালু হবে।",
                        "Selected $plan. No real payment was processed; this is a demo preview until a billing gateway is configured."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedPlanName = null }) { Text("OK") }
            }
        )
    }
}

@Composable
fun HelpSupportScreen(lang: String) {
    var supportPhone by remember { mutableStateOf("Configure in Settings") }
    var supportEmail by remember { mutableStateOf("Configure in Settings") }
    var whatsappHandle by remember { mutableStateOf("Configure in Settings") }
    var telegramHandle by remember { mutableStateOf("Configure in Settings") }
    var expandedFaq by remember { mutableIntStateOf(-1) }

    val faqs = listOf(
        tr(lang, "কীভাবে নতুন বিক্রয় যোগ করবো?", "How to add a new sale?") to tr(lang, "হোম বা বিক্রয় মেনু থেকে '+ নতুন বিক্রয় করুন' বাটনে ট্যাপ করুন।", "Tap '+ New Sale' from Home or Sales screen."),
        tr(lang, "লাভ-ক্ষতি কীভাবে হিসাব হয়?", "How is profit calculated?") to tr(lang, "বিক্রয় আয় থেকে পণ্যের ক্রয়মূল্য (COGS) এবং ব্যবসায়িক ব্যয় বাদ দিয়ে নিট লাভ হিসাব করা হয়।", "Net Profit = (Sales Revenue - COGS) - Business Expenses."),
        tr(lang, "ডাটা ব্যাকআপ কীভাবে রাখবো?", "How do I backup my data?") to tr(lang, "সেটিংস > ব্যাকআপ থেকে JSON ফাইল এক্সপোর্ট করুন এবং ক্লাউড সিঙ্ক সর্বদা চালু থাকে।", "Export JSON from Settings > Backup; Firebase cloud sync runs automatically.")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(lang, "সাপোর্ট যোগাযোগ (কনফিগারযোগ্য)", "Support Contacts (Configurable)"), fontWeight = FontWeight.Bold)
                    Text(tr(lang, "সাপোর্ট সময়: সকাল ৯টা - রাত ৯টা (শনি-বৃহস্পতি)", "Support Hours: 9 AM - 9 PM (Sat-Thu)"), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = whatsappHandle, onValueChange = { whatsappHandle = it }, label = { Text("WhatsApp Support") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = telegramHandle, onValueChange = { telegramHandle = it }, label = { Text("Telegram Support") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Email Support") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Phone Support") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item { Text(tr(lang, "সাধারণ প্রশ্নোত্তর (FAQ)", "Frequently Asked Questions"), fontWeight = FontWeight.Bold) }
        items(faqs.size) { idx ->
            val (q, a) = faqs[idx]
            Card(
                modifier = Modifier.fillMaxWidth().clickable { expandedFaq = if (expandedFaq == idx) -1 else idx },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(q, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                    if (expandedFaq == idx) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(a, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutAppScreen(lang: String) {
    var policyText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(painter = painterResource(R.drawable.ic_hisab_logo), contentDescription = "App Logo", modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)))
                    Text("ব্যবসা হিসাব PRO BD", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                    Text("Version 1.0.0", style = MaterialTheme.typography.bodySmall)
                    Text(
                        tr(
                            lang,
                            "আপনার ব্যবসার সম্পূর্ণ হিসাব, বিক্রয়, ক্রয়, স্টক, লেজার, রিপোর্ট এবং AI মার্কেটিং এক অ্যাপেই।",
                            "Complete Bangladeshi business accounting, inventory, ledger, reports, and AI promo studio."
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = {
                            policyText = tr(lang, "আপনার সকল ব্যবসার তথ্য আপনার Firebase একাউন্টে এনক্রিপ্টেড অবস্থায় সংরক্ষিত থাকে।", "All business data is securely isolated under your authenticated Firebase user account.")
                        }) {
                            Text(tr(lang, "গোপনীয়তা নীতি", "Privacy Policy"))
                        }
                        OutlinedButton(onClick = {
                            policyText = tr(lang, "এই অ্যাপটি ব্যবসায়িক হিসাব সংরক্ষণের জন্য নির্মিত। নিয়মিত JSON ব্যাকআপ নেওয়ার পরামর্শ দেওয়া হচ্ছে।", "Built for business accounting. Regular JSON backups are recommended.")
                        }) {
                            Text(tr(lang, "শর্তাবলী", "Terms"))
                        }
                    }
                }
            }
        }
    }

    policyText?.let { txt ->
        AlertDialog(
            onDismissRequest = { policyText = null },
            title = { Text("ব্যবসা হিসাব PRO BD") },
            text = { Text(txt) },
            confirmButton = { TextButton(onClick = { policyText = null }) { Text("OK") } }
        )
    }
}
