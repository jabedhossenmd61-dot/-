package com.example.ui.screens

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.R
import com.example.core.tr
import com.example.data.model.BusinessProfile
import com.example.data.model.Party
import com.example.data.model.UiState
import com.example.data.repository.AuthPrefsStore
import com.example.data.repository.authStateFlow
import com.example.data.repository.signOut
import com.example.ui.components.ConfirmationDialog
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.HisabProTheme
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryGreen
import com.example.ui.viewmodel.HisabViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun HisabProRoot() {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var isLocalRegistered by remember { mutableStateOf(AuthPrefsStore.isLocalRegistered(context)) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    Box(modifier = Modifier.fillMaxSize()) {
        if (currentUser == null && !isLocalRegistered) {
            HisabProTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onLocalRegistered = { isLocalRegistered = true }
                )
            }
        } else {
            val isCloudAuthenticated = currentUser != null
            val uid = currentUser?.uid ?: "local_user"
            val sessionKey = if (isCloudAuthenticated) "cloud_$uid" else "local_user"
            key(sessionKey) {
                val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
                val pendingRegistration = remember(sessionKey) { AuthPrefsStore.consumePendingRegistration(context) }
                val viewModel: HisabViewModel = viewModel(
                    key = sessionKey,
                    factory = HisabViewModel.provideFactory(
                        context = context,
                        databaseId = databaseId,
                        currentUserId = uid,
                        isCloudAuthenticated = isCloudAuthenticated,
                        pendingRegistration = pendingRegistration
                    )
                )
                AuthenticatedHisabHost(
                    viewModel = viewModel,
                    isCloudAuthenticated = isCloudAuthenticated,
                    onLocalLogout = {
                        AuthPrefsStore.clearLocalSession(context)
                        isLocalRegistered = false
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut()
        ) {
            HisabProTheme {
                SplashOverlayScreen(onFinished = { showSplash = false })
            }
        }
    }
}

@Composable
private fun AuthenticatedHisabHost(
    viewModel: HisabViewModel,
    isCloudAuthenticated: Boolean,
    onLocalLogout: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val isPinUnlocked by viewModel.isPinUnlocked.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data ?: BusinessProfile(userId = viewModel.currentUserId)

    HisabProTheme(darkTheme = profile.darkMode) {
        if (profile.pinEnabled && profile.pinCode.isNotBlank() && !isPinUnlocked) {
            PinLockScreen(
                expectedPin = profile.pinCode,
                businessName = profile.businessName,
                onUnlocked = { viewModel.unlockPin() }
            )
        } else {
            HisabMainShell(
                viewModel = viewModel,
                profile = profile,
                isProfileLoading = profileUi is UiState.Loading,
                isCloudAuthenticated = isCloudAuthenticated,
                onLocalLogout = onLocalLogout
            )
        }
    }
}

private data class DrawerNavItem(
    val title: String,
    @DrawableRes val logoRes: Int,
    val route: String,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HisabMainShell(
    viewModel: HisabViewModel,
    profile: BusinessProfile,
    isProfileLoading: Boolean,
    isCloudAuthenticated: Boolean,
    onLocalLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val productsUi by viewModel.productsState.collectAsStateWithLifecycle()
    val customersUi by viewModel.customersState.collectAsStateWithLifecycle()
    val suppliersUi by viewModel.suppliersState.collectAsStateWithLifecycle()
    val salesUi by viewModel.salesState.collectAsStateWithLifecycle()
    val purchasesUi by viewModel.purchasesState.collectAsStateWithLifecycle()
    val cashMemosUi by viewModel.cashMemosState.collectAsStateWithLifecycle()
    val receiptsUi by viewModel.receiptsState.collectAsStateWithLifecycle()
    val ledgerUi by viewModel.ledgerState.collectAsStateWithLifecycle()
    val notificationsUi by viewModel.notificationsState.collectAsStateWithLifecycle()
    val summary by viewModel.summaryState.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val aiInsightState by viewModel.aiInsightState.collectAsStateWithLifecycle()
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()
    val aiVideoState by viewModel.aiVideoState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val products = (productsUi as? UiState.Success)?.data.orEmpty()
    val customers = (customersUi as? UiState.Success)?.data.orEmpty()
    val suppliers = (suppliersUi as? UiState.Success)?.data.orEmpty()
    val sales = (salesUi as? UiState.Success)?.data.orEmpty()
    val purchases = (purchasesUi as? UiState.Success)?.data.orEmpty()
    val cashMemos = (cashMemosUi as? UiState.Success)?.data.orEmpty()
    val receipts = (receiptsUi as? UiState.Success)?.data.orEmpty()
    val ledgerEntries = (ledgerUi as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsUi as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    val lang = profile.language
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val isFormRoute = currentRoute == Routes.ADD_PRODUCT || currentRoute.startsWith("edit_product")

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun navigateTo(route: String) {
        scope.launch { drawerState.close() }
        if (currentRoute == route) return
        if (route == Routes.HOME) {
            val popped = navController.popBackStack(Routes.HOME, inclusive = false)
            if (!popped) {
                navController.navigate(Routes.HOME) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                }
            }
            return
        }
        val topLevelRoutes = setOf(Routes.SALES, Routes.REPORTS, Routes.LEDGER, Routes.ACCOUNT)
        if (route in topLevelRoutes) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    val drawerItems = listOf(
        DrawerNavItem(tr(lang, "হোম", "Home"), R.drawable.img_logo_home_1797271383277, Routes.HOME, "drawer_home"),
        DrawerNavItem(tr(lang, "বিক্রয়", "Sales"), R.drawable.img_logo_sales_1797271382389, Routes.SALES, "drawer_sales"),
        DrawerNavItem(tr(lang, "ক্রয়", "Purchase"), R.drawable.img_logo_purchase_1797271382371, Routes.PURCHASE, "drawer_purchase"),
        DrawerNavItem(tr(lang, "ক্যাশ মেমো", "Cash Memo"), R.drawable.img_logo_cash_memo_1797271384115, Routes.CASH_MEMO, "drawer_cash_memo"),
        DrawerNavItem(tr(lang, "রসিদ", "Receipt"), R.drawable.img_logo_receipt_1797271406326, Routes.RECEIPT, "drawer_receipt"),
        DrawerNavItem(tr(lang, "লেজার", "Ledger"), R.drawable.img_logo_ledger_1797271384855, Routes.LEDGER, "drawer_ledger"),
        DrawerNavItem(tr(lang, "রিপোর্ট", "Reports"), R.drawable.img_logo_reports_1797271407307, Routes.REPORTS, "drawer_reports"),
        DrawerNavItem(tr(lang, "স্টক ম্যানেজমেন্ট", "Stock Management"), R.drawable.img_logo_stock_1797271405530, Routes.STOCK, "drawer_stock"),
        DrawerNavItem(tr(lang, "ক্রেতা ও সরবরাহকারী", "Supplier & Customer"), R.drawable.img_logo_parties_1797271424235, Routes.PARTIES, "drawer_parties"),
        DrawerNavItem(tr(lang, "AI মিডিয়া স্টুডিও", "AI Media Studio"), R.drawable.img_logo_ai_1797271405640, Routes.AI_STUDIO, "drawer_ai_studio"),
        DrawerNavItem(tr(lang, "ব্যবসা সেটিংস", "Business Settings"), R.drawable.img_logo_settings_1797271425184, Routes.SETTINGS, "drawer_settings"),
        DrawerNavItem(tr(lang, "ব্যাকআপ ও ডাটা", "Backup & Data"), R.drawable.img_logo_settings_1797271425184, Routes.SETTINGS, "drawer_backup"),
        DrawerNavItem(tr(lang, "সহায়তা ও সাপোর্ট", "Help & Support"), R.drawable.ic_hisab_logo, Routes.HELP, "drawer_help"),
        DrawerNavItem(tr(lang, "প্রিমিয়াম ভার্সন", "Premium Version"), R.drawable.img_logo_premium_1797271425563, Routes.PREMIUM, "drawer_premium"),
        DrawerNavItem(tr(lang, "অ্যাপ সম্পর্কে", "About App"), R.drawable.ic_hisab_logo, Routes.ABOUT, "drawer_about")
    )

    val screenTitle = when {
        currentRoute == Routes.HOME -> profile.businessName
        currentRoute == Routes.SALES -> tr(lang, "বিক্রয় ব্যবস্থাপনা", "Sales")
        currentRoute == Routes.PURCHASE -> tr(lang, "ক্রয় ব্যবস্থাপনা", "Purchase")
        currentRoute == Routes.CASH_MEMO -> tr(lang, "ক্যাশ মেমো", "Cash Memo")
        currentRoute == Routes.RECEIPT -> tr(lang, "পেমেন্ট রসিদ", "Receipts")
        currentRoute == Routes.LEDGER -> tr(lang, "লেজার হিসাব", "Ledger")
        currentRoute == Routes.REPORTS -> tr(lang, "রিপোর্ট ও বিশ্লেষণ", "Reports & Analytics")
        currentRoute == Routes.STOCK -> tr(lang, "স্টক ম্যানেজমেন্ট", "Stock Management")
        currentRoute == Routes.PARTIES -> tr(lang, "ক্রেতা ও সরবরাহকারী", "Customers & Suppliers")
        currentRoute == Routes.AI_STUDIO -> tr(lang, "AI মিডিয়া স্টুডিও", "AI Media Studio")
        currentRoute == Routes.SETTINGS -> tr(lang, "ব্যবসা সেটিংস", "Business Settings")
        currentRoute == Routes.ACCOUNT -> tr(lang, "একাউন্ট ও প্রোফাইল", "Account")
        currentRoute == Routes.NOTIFICATIONS -> tr(lang, "নোটিফিকেশন", "Notifications")
        currentRoute == Routes.PREMIUM -> tr(lang, "প্রিমিয়াম প্ল্যান", "Premium Version")
        currentRoute == Routes.HELP -> tr(lang, "সহায়তা ও সাপোর্ট", "Help & Support")
        currentRoute == Routes.ABOUT -> tr(lang, "অ্যাপ সম্পর্কে", "About App")
        else -> "ব্যবসা হিসাব PRO BD"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isFormRoute,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(DarkGreen, PrimaryGreen)))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile.logoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(profile.logoUri),
                                    contentDescription = "Business Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_hisab_logo),
                                    contentDescription = "App Logo",
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.businessName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.ownerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.businessType,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    drawerItems.forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item.title, fontWeight = FontWeight.Medium) },
                            icon = {
                                Image(
                                    painter = painterResource(id = item.logoRes),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            },
                            selected = currentRoute == item.route && item.tag != "drawer_backup",
                            onClick = { navigateTo(item.route) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = LightGreen,
                                selectedIconColor = PrimaryGreen,
                                selectedTextColor = DarkGreen
                            ),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag(item.tag)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text(tr(lang, "লগআউট", "Logout"), color = ExpenseRose, fontWeight = FontWeight.SemiBold) },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ExpenseRose) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showLogoutConfirm = true
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_logout")
                    )
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isFormRoute) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PrimaryGreen,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_button")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = tr(lang, "মেনু খুলুন", "Open Menu"))
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentRoute == Routes.HOME) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_hisab_logo),
                                        contentDescription = "Business Logo",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Column {
                                    Text(
                                        text = screenTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (currentRoute == Routes.HOME) {
                                        Text(
                                            text = "ব্যবসা হিসাব PRO BD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navigateTo(Routes.NOTIFICATIONS) },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = ExpenseRose, contentColor = Color.White) {
                                                Text(if (unreadCount > 99) "99+" else "$unreadCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = tr(lang, "নোটিফিকেশন", "Notifications"))
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.testTag("overflow_menu_button")
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = tr(lang, "আরও অপশন", "More Options"))
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "স্টক ম্যানেজমেন্ট", "Stock Management")) },
                                        leadingIcon = {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_logo_stock_1797271405530),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        onClick = { showOverflowMenu = false; navigateTo(Routes.STOCK) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "ক্রেতা ও সরবরাহকারী", "Customers & Suppliers")) },
                                        leadingIcon = {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_logo_parties_1797271424235),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        onClick = { showOverflowMenu = false; navigateTo(Routes.PARTIES) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "AI মিডিয়া স্টুডিও", "AI Media Studio")) },
                                        leadingIcon = {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_logo_ai_1797271405640),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        onClick = { showOverflowMenu = false; navigateTo(Routes.AI_STUDIO) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "ব্যবসা সেটিংস", "Business Settings")) },
                                        leadingIcon = {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_logo_settings_1797271425184),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        onClick = { showOverflowMenu = false; navigateTo(Routes.SETTINGS) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "অ্যাপ সম্পর্কে", "About App")) },
                                        leadingIcon = {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_hisab_logo),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        },
                                        onClick = { showOverflowMenu = false; navigateTo(Routes.ABOUT) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr(lang, "লগআউট", "Logout"), color = ExpenseRose) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ExpenseRose) },
                                        onClick = { showOverflowMenu = false; showLogoutConfirm = true }
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isFormRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == Routes.SALES,
                            onClick = { navigateTo(Routes.SALES) },
                            icon = {
                                BottomLogoIcon(
                                    resId = R.drawable.img_logo_sales_1797271382389,
                                    contentDescription = tr(lang, "লেনদেন", "Transactions"),
                                    selected = currentRoute == Routes.SALES
                                )
                            },
                            label = { Text(tr(lang, "লেনদেন", "Transactions"), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = PrimaryGreen,
                                indicatorColor = LightGreen
                            ),
                            modifier = Modifier.testTag("nav_transactions")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.REPORTS,
                            onClick = { navigateTo(Routes.REPORTS) },
                            icon = {
                                BottomLogoIcon(
                                    resId = R.drawable.img_logo_reports_1797271407307,
                                    contentDescription = tr(lang, "রিপোর্ট", "Reports"),
                                    selected = currentRoute == Routes.REPORTS
                                )
                            },
                            label = { Text(tr(lang, "রিপোর্ট", "Reports"), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = PrimaryGreen,
                                indicatorColor = LightGreen
                            ),
                            modifier = Modifier.testTag("nav_reports")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.HOME,
                            onClick = { navigateTo(Routes.HOME) },
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (currentRoute == Routes.HOME) 2.dp else 1.dp,
                                            color = if (currentRoute == Routes.HOME) PrimaryGreen else SecondaryGreen.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_logo_home_1797271383277),
                                        contentDescription = tr(lang, "হোম", "Home"),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            },
                            label = { Text(tr(lang, "হোম", "Home"), maxLines = 1, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = PrimaryGreen,
                                indicatorColor = LightGreen
                            ),
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.LEDGER,
                            onClick = { navigateTo(Routes.LEDGER) },
                            icon = {
                                BottomLogoIcon(
                                    resId = R.drawable.img_logo_ledger_1797271384855,
                                    contentDescription = tr(lang, "লেজার", "Ledger"),
                                    selected = currentRoute == Routes.LEDGER
                                )
                            },
                            label = { Text(tr(lang, "লেজার", "Ledger"), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = PrimaryGreen,
                                indicatorColor = LightGreen
                            ),
                            modifier = Modifier.testTag("nav_ledger")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.ACCOUNT,
                            onClick = { navigateTo(Routes.ACCOUNT) },
                            icon = {
                                BottomLogoIcon(
                                    resId = R.drawable.img_logo_account_1797271406895,
                                    contentDescription = tr(lang, "একাউন্ট", "Account"),
                                    selected = currentRoute == Routes.ACCOUNT
                                )
                            },
                            label = { Text(tr(lang, "একাউন্ট", "Account"), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = PrimaryGreen,
                                indicatorColor = LightGreen
                            ),
                            modifier = Modifier.testTag("nav_account")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    if (isProfileLoading || isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = SecondaryGreen
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                profile = profile,
                                summary = summary,
                                recentTransactions = recentTransactions,
                                aiInsightState = aiInsightState,
                                onGenerateInsights = { viewModel.generateInsights(lang) },
                                onNavigate = { navigateTo(it) }
                            )
                        }

                        composable(Routes.SALES) {
                            InvoiceManagementScreen(
                                mode = InvoiceFormMode.SALE,
                                profile = profile,
                                invoices = sales,
                                parties = customers,
                                products = products,
                                onQuickAddParty = { name, phone, onCreated ->
                                    viewModel.saveParty(
                                        isCustomer = true,
                                        party = Party(name = name, phone = phone),
                                        successMsg = tr(lang, "ক্রেতা যোগ হয়েছে", "Customer added"),
                                        onSaved = onCreated
                                    )
                                },
                                onSaveInvoice = { doc, onDone ->
                                    viewModel.saveSale(doc, tr(lang, "বিক্রয় সংরক্ষিত হয়েছে", "Sale saved"), onDone)
                                }
                            )
                        }

                        composable(Routes.PURCHASE) {
                            InvoiceManagementScreen(
                                mode = InvoiceFormMode.PURCHASE,
                                profile = profile,
                                invoices = purchases,
                                parties = suppliers,
                                products = products,
                                onQuickAddParty = { name, phone, onCreated ->
                                    viewModel.saveParty(
                                        isCustomer = false,
                                        party = Party(name = name, phone = phone),
                                        successMsg = tr(lang, "সরবরাহকারী যোগ হয়েছে", "Supplier added"),
                                        onSaved = onCreated
                                    )
                                },
                                onSaveInvoice = { doc, onDone ->
                                    viewModel.savePurchase(doc, tr(lang, "ক্রয় সংরক্ষিত ও স্টক আপডেট হয়েছে", "Purchase saved & stock updated"), onDone)
                                }
                            )
                        }

                        composable(Routes.CASH_MEMO) {
                            InvoiceManagementScreen(
                                mode = InvoiceFormMode.CASH_MEMO,
                                profile = profile,
                                invoices = cashMemos,
                                parties = customers,
                                products = products,
                                onQuickAddParty = { name, phone, onCreated ->
                                    viewModel.saveParty(
                                        isCustomer = true,
                                        party = Party(name = name, phone = phone),
                                        successMsg = tr(lang, "ক্রেতা যোগ হয়েছে", "Customer added"),
                                        onSaved = onCreated
                                    )
                                },
                                onSaveInvoice = { doc, onDone ->
                                    viewModel.saveCashMemo(doc, tr(lang, "ক্যাশ মেমো সংরক্ষিত হয়েছে", "Cash memo saved"), onDone)
                                }
                            )
                        }

                        composable(Routes.RECEIPT) {
                            ReceiptManagementScreen(
                                profile = profile,
                                receipts = receipts,
                                customers = customers,
                                onSaveReceipt = { rec, onDone ->
                                    viewModel.saveReceipt(rec, tr(lang, "রসিদ সংরক্ষিত হয়েছে", "Receipt saved"), onDone)
                                }
                            )
                        }

                        composable(Routes.LEDGER) {
                            LedgerManagementScreen(
                                profile = profile,
                                summary = summary,
                                entries = ledgerEntries,
                                onSaveEntry = { entry, onDone ->
                                    viewModel.saveLedgerEntry(entry, tr(lang, "লেজার এন্ট্রি সংরক্ষিত হয়েছে", "Ledger entry saved"), onDone)
                                },
                                onDeleteEntry = { id ->
                                    viewModel.deleteLedgerEntry(id, tr(lang, "এন্ট্রি মুছে ফেলা হয়েছে", "Entry deleted"))
                                }
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsAnalyticsScreen(
                                profile = profile,
                                summary = summary,
                                sales = sales,
                                purchases = purchases,
                                receipts = receipts,
                                products = products,
                                ledgerEntries = ledgerEntries
                            )
                        }

                        composable(Routes.STOCK) {
                            StockManagementScreen(
                                profile = profile,
                                summary = summary,
                                products = products,
                                onAddProduct = { navigateTo(Routes.ADD_PRODUCT) },
                                onEditProduct = { productId -> navigateTo(Routes.editProduct(productId)) },
                                onDeleteProduct = { productId ->
                                    viewModel.deleteProduct(productId, tr(lang, "পণ্য মুছে ফেলা হয়েছে", "Product deleted"))
                                }
                            )
                        }

                        composable(Routes.ADD_PRODUCT) {
                            AddEditProductScreen(
                                profile = profile,
                                existingProduct = null,
                                nextCodeSuggestion = "PRD-${101 + products.size}",
                                onNavigateToAiStudio = { navigateTo(Routes.AI_STUDIO) },
                                onSave = { prod, onDone ->
                                    viewModel.saveProduct(prod, tr(lang, "পণ্য সংরক্ষিত হয়েছে", "Product saved"), onDone)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.EDIT_PRODUCT,
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { entry ->
                            val productId = entry.arguments?.getString("productId").orEmpty()
                            val existing = products.firstOrNull { it.id == productId }
                            AddEditProductScreen(
                                profile = profile,
                                existingProduct = existing,
                                nextCodeSuggestion = existing?.code ?: "PRD-${101 + products.size}",
                                onNavigateToAiStudio = { navigateTo(Routes.AI_STUDIO) },
                                onSave = { prod, onDone ->
                                    viewModel.saveProduct(prod, tr(lang, "পণ্য আপডেট হয়েছে", "Product updated"), onDone)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PARTIES) {
                            PartiesManagementScreen(
                                profile = profile,
                                suppliers = suppliers,
                                customers = customers,
                                sales = sales,
                                purchases = purchases,
                                onSaveParty = { isCust, party, onDone ->
                                    viewModel.saveParty(
                                        isCustomer = isCust,
                                        party = party,
                                        successMsg = tr(lang, "তথ্য সংরক্ষিত হয়েছে", "Saved successfully"),
                                        onSaved = { onDone() }
                                    )
                                },
                                onDeleteParty = { isCust, id ->
                                    viewModel.deleteParty(isCust, id, tr(lang, "মুছে ফেলা হয়েছে", "Deleted"))
                                }
                            )
                        }

                        composable(Routes.AI_STUDIO) {
                            AiMediaStudioScreen(
                                lang = lang,
                                imageState = aiImageState,
                                videoState = aiVideoState,
                                onGenerateImage = { prompt, size, ratio ->
                                    viewModel.generateAiImage(context, prompt, size, ratio)
                                },
                                onGenerateVideo = { photo, prompt, ratio ->
                                    viewModel.generatePromoVideo(context, photo, prompt, ratio, lang)
                                }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            BusinessSettingsScreen(
                                profile = profile,
                                products = products,
                                customers = customers,
                                suppliers = suppliers,
                                ledgerEntries = ledgerEntries,
                                onSaveProfile = { updated ->
                                    viewModel.updateProfile(updated, tr(lang, "সেটিংস সংরক্ষিত হয়েছে", "Settings saved"))
                                },
                                onRestoreJson = { json ->
                                    viewModel.restoreFromJson(json, tr(lang, "ব্যাকআপ রিস্টোর সম্পন্ন", "Backup restored"))
                                },
                                onResetAllData = {
                                    viewModel.resetAllBusinessData(tr(lang, "সকল ডাটা রিসেট হয়েছে", "All data reset"))
                                },
                                onNavigate = { navigateTo(it) },
                                onLogout = { showLogoutConfirm = true }
                            )
                        }

                        composable(Routes.ACCOUNT) {
                            AccountScreen(
                                profile = profile,
                                onNavigate = { navigateTo(it) },
                                onLogout = { showLogoutConfirm = true }
                            )
                        }

                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                lang = lang,
                                notifications = notifications,
                                onMarkRead = { viewModel.markNotificationRead(it) },
                                onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                onDelete = { viewModel.deleteNotification(it) }
                            )
                        }

                        composable(Routes.PREMIUM) {
                            PremiumScreen(lang = lang)
                        }

                        composable(Routes.HELP) {
                            HelpSupportScreen(lang = lang)
                        }

                        composable(Routes.ABOUT) {
                            AboutAppScreen(lang = lang)
                        }
                    }
                }
            }
        }
    }

    if (showLogoutConfirm) {
        ConfirmationDialog(
            title = tr(lang, "লগআউট করতে চান?", "Log out of ব্যবসা হিসাব?"),
            message = if (isCloudAuthenticated) {
                tr(lang, "আপনার সকল ডাটা ক্লাউডে নিরাপদ থাকবে।", "Your business records remain safely synced in Firestore.")
            } else {
                tr(lang, "আপনার সকল ডাটা এই ডিভাইসে নিরাপদ থাকবে।", "Your business records remain safely stored on this device.")
            },
            confirmText = tr(lang, "লগআউট", "Logout"),
            cancelText = tr(lang, "বাতিল", "Cancel"),
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                if (isCloudAuthenticated) {
                    signOut(credentialManager = credentialManager, scope = scope) {
                        onLocalLogout()
                    }
                } else {
                    onLocalLogout()
                }
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}

@Composable
private fun BottomLogoIcon(
    @DrawableRes resId: Int,
    contentDescription: String,
    selected: Boolean
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(if (selected) 28.dp else 25.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (selected) Modifier.border(1.5.dp, PrimaryGreen, RoundedCornerShape(8.dp))
                else Modifier
            )
    )
}

