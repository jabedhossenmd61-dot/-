package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiAspectRatioOption
import com.example.ai.AiImageSizeOption
import com.example.ai.AiStudioService
import com.example.ai.PromoVideoEncoder
import com.example.ai.VideoAspectRatio
import com.example.ai.VideoMotionPlan
import com.example.core.isToday
import com.example.data.model.AccountingSummary
import com.example.data.model.AppNotification
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.LedgerEntry
import com.example.data.model.Party
import com.example.data.model.Product
import com.example.data.model.Receipt
import com.example.data.model.RecentTransactionUi
import com.example.data.model.UiState
import com.example.data.repository.HisabBackupHelper
import com.example.data.repository.HisabDataSource
import com.example.data.repository.HisabRepository
import com.example.data.repository.LocalHisabRepository
import com.example.data.repository.PendingRegistrationData
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "HisabVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AiImageUiState {
    data object Idle : AiImageUiState
    data object Loading : AiImageUiState
    data class Success(val bitmap: Bitmap, val savedPath: String?) : AiImageUiState
    data class Error(val message: String) : AiImageUiState
}

sealed interface AiVideoUiState {
    data object Idle : AiVideoUiState
    data class Loading(val stage: String) : AiVideoUiState
    data class Success(val videoFile: File, val plan: VideoMotionPlan, val aspectRatio: VideoAspectRatio) : AiVideoUiState
    data class Error(val message: String) : AiVideoUiState
}

sealed interface AiInsightUiState {
    data object Idle : AiInsightUiState
    data object Loading : AiInsightUiState
    data class Success(val text: String) : AiInsightUiState
    data class Error(val message: String) : AiInsightUiState
}

class HisabViewModel(
    private val repository: HisabDataSource,
    private val aiService: AiStudioService,
    val currentUserId: String,
    private val pendingRegistration: PendingRegistrationData? = null
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _aiImageState = MutableStateFlow<AiImageUiState>(AiImageUiState.Idle)
    val aiImageState: StateFlow<AiImageUiState> = _aiImageState.asStateFlow()

    private val _aiVideoState = MutableStateFlow<AiVideoUiState>(AiVideoUiState.Idle)
    val aiVideoState: StateFlow<AiVideoUiState> = _aiVideoState.asStateFlow()

    private val _aiInsightState = MutableStateFlow<AiInsightUiState>(AiInsightUiState.Idle)
    val aiInsightState: StateFlow<AiInsightUiState> = _aiInsightState.asStateFlow()

    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked: StateFlow<Boolean> = _isPinUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(pendingRegistration)
        }
    }

    private fun <T> Flow<T>.toUiState(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    val profileState: StateFlow<UiState<BusinessProfile>> = repository.observeProfile()
        .map { it ?: BusinessProfile(userId = currentUserId) }
        .toUiState()

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts().toUiState()
    val customersState: StateFlow<UiState<List<Party>>> = repository.observeCustomers().toUiState()
    val suppliersState: StateFlow<UiState<List<Party>>> = repository.observeSuppliers().toUiState()
    val salesState: StateFlow<UiState<List<InvoiceDocument>>> = repository.observeSales().toUiState()
    val purchasesState: StateFlow<UiState<List<InvoiceDocument>>> = repository.observePurchases().toUiState()
    val cashMemosState: StateFlow<UiState<List<InvoiceDocument>>> = repository.observeCashMemos().toUiState()
    val receiptsState: StateFlow<UiState<List<Receipt>>> = repository.observeReceipts().toUiState()
    val ledgerState: StateFlow<UiState<List<LedgerEntry>>> = repository.observeLedgerEntries().toUiState()
    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications().toUiState()

    val summaryState: StateFlow<AccountingSummary> = combine(
        salesState,
        purchasesState,
        productsState,
        customersState,
        suppliersState
    ) { salesUi, purchasesUi, productsUi, customersUi, suppliersUi ->
        val sales = (salesUi as? UiState.Success)?.data.orEmpty()
        val purchases = (purchasesUi as? UiState.Success)?.data.orEmpty()
        val products = (productsUi as? UiState.Success)?.data.orEmpty()
        val customers = (customersUi as? UiState.Success)?.data.orEmpty()
        val suppliers = (suppliersUi as? UiState.Success)?.data.orEmpty()
        Triple(sales to purchases, products, customers to suppliers)
    }.combine(ledgerState) { (salesPurchases, products, custSup), ledgerUi ->
        val (sales, purchases) = salesPurchases
        val (customers, suppliers) = custSup
        val ledger = (ledgerUi as? UiState.Success)?.data.orEmpty()

        val todaySales = sales.filter { isToday(it.dateMillis) }.sumOf { it.grandTotal }
        val todayCogs = sales.filter { isToday(it.dateMillis) }.sumOf { it.totalCost }
        val todayPurchase = purchases.filter { isToday(it.dateMillis) }.sumOf { it.grandTotal }
        val todayExpenses = ledger.filter { it.entryType == "EXPENSE" && isToday(it.dateMillis) }.sumOf { it.amount }
        val todayProfit = (todaySales - todayCogs) - todayExpenses

        val totalSales = sales.sumOf { it.grandTotal }
        val totalPurchase = purchases.sumOf { it.grandTotal }
        val totalCogs = sales.sumOf { it.totalCost }
        val grossProfit = totalSales - totalCogs
        val totalExpenses = ledger.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
        val totalOtherIncome = ledger.filter { it.entryType == "INCOME" }.sumOf { it.amount }
        val netProfit = grossProfit + totalOtherIncome - totalExpenses

        val totalReceivable = customers.sumOf { it.dueAmount } +
            ledger.filter { it.entryType == "RECEIVABLE" }.sumOf { it.amount }
        val totalPayable = suppliers.sumOf { it.dueAmount } +
            ledger.filter { it.entryType == "PAYABLE" }.sumOf { it.amount }

        val stockValue = products.sumOf { it.purchasePrice * it.stockQuantity }
        val lowStock = products.count { it.stockQuantity in 1..it.lowStockThreshold }
        val outOfStock = products.count { it.stockQuantity <= 0L }

        AccountingSummary(
            todaySales = todaySales,
            todayPurchase = todayPurchase,
            todayProfit = todayProfit,
            todayExpenses = todayExpenses,
            totalSales = totalSales,
            totalPurchase = totalPurchase,
            totalCogs = totalCogs,
            grossProfit = grossProfit,
            totalExpenses = totalExpenses,
            totalOtherIncome = totalOtherIncome,
            netProfit = netProfit,
            totalReceivable = totalReceivable,
            totalPayable = totalPayable,
            totalStockValue = stockValue,
            lowStockCount = lowStock,
            outOfStockCount = outOfStock
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AccountingSummary())

    val recentTransactions: StateFlow<List<RecentTransactionUi>> = combine(
        salesState,
        purchasesState,
        receiptsState,
        ledgerState
    ) { salesUi, purchasesUi, receiptsUi, ledgerUi ->
        val items = mutableListOf<RecentTransactionUi>()
        (salesUi as? UiState.Success)?.data?.forEach {
            items.add(
                RecentTransactionUi(
                    id = it.id,
                    type = "SALE",
                    title = it.invoiceNumber,
                    partyName = it.partyName,
                    dateMillis = it.dateMillis,
                    amount = it.grandTotal,
                    status = it.paymentStatus,
                    isPositive = true
                )
            )
        }
        (purchasesUi as? UiState.Success)?.data?.forEach {
            items.add(
                RecentTransactionUi(
                    id = it.id,
                    type = "PURCHASE",
                    title = it.invoiceNumber,
                    partyName = it.partyName,
                    dateMillis = it.dateMillis,
                    amount = it.grandTotal,
                    status = it.paymentStatus,
                    isPositive = false
                )
            )
        }
        (receiptsUi as? UiState.Success)?.data?.forEach {
            items.add(
                RecentTransactionUi(
                    id = it.id,
                    type = "RECEIPT",
                    title = it.receiptNumber,
                    partyName = it.customerName,
                    dateMillis = it.dateMillis,
                    amount = it.amount,
                    status = it.paymentStatus,
                    isPositive = true
                )
            )
        }
        (ledgerUi as? UiState.Success)?.data?.forEach {
            items.add(
                RecentTransactionUi(
                    id = it.id,
                    type = it.entryType,
                    title = it.accountName,
                    partyName = it.partyName,
                    dateMillis = it.dateMillis,
                    amount = it.amount,
                    status = it.paymentStatus,
                    isPositive = it.entryType in listOf("INCOME", "PAYMENT_IN", "RECEIVABLE")
                )
            )
        }
        items.sortedByDescending { it.dateMillis }.take(15)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun unlockPin() {
        _isPinUnlocked.value = true
    }

    fun updateProfile(profile: BusinessProfile, successMsg: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfile(profile)
            _isBusy.value = false
            _toastMessage.value = if (res.isSuccess) successMsg else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun saveProduct(product: Product, successMsg: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveProduct(product)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun deleteProduct(productId: String, successMsg: String) {
        viewModelScope.launch {
            val res = repository.deleteProduct(productId)
            _toastMessage.value = if (res.isSuccess) successMsg else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun saveParty(isCustomer: Boolean, party: Party, successMsg: String, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveParty(isCustomer, party)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onSaved(res.getOrNull().orEmpty())
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun deleteParty(isCustomer: Boolean, partyId: String, successMsg: String) {
        viewModelScope.launch {
            val res = repository.deleteParty(isCustomer, partyId)
            _toastMessage.value = if (res.isSuccess) successMsg else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun saveSale(invoice: InvoiceDocument, successMsg: String, onDone: () -> Unit = {}) {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val customers = (customersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveSale(invoice, products, customers)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun savePurchase(invoice: InvoiceDocument, successMsg: String, onDone: () -> Unit = {}) {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val suppliers = (suppliersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePurchase(invoice, products, suppliers)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun saveCashMemo(memo: InvoiceDocument, successMsg: String, onDone: () -> Unit = {}) {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveCashMemo(memo, products)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun saveReceipt(receipt: Receipt, successMsg: String, onDone: () -> Unit = {}) {
        val customers = (customersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveReceipt(receipt, customers)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun saveLedgerEntry(entry: LedgerEntry, successMsg: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveLedgerEntry(entry)
            _isBusy.value = false
            if (res.isSuccess) {
                _toastMessage.value = successMsg
                onDone()
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed"
            }
        }
    }

    fun deleteLedgerEntry(entryId: String, successMsg: String) {
        viewModelScope.launch {
            val res = repository.deleteLedgerEntry(entryId)
            _toastMessage.value = if (res.isSuccess) successMsg else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val list = (notificationsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch { repository.markAllNotificationsRead(list) }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun restoreFromJson(json: String, successMsgPrefix: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: BusinessProfile(userId = currentUserId)
        viewModelScope.launch {
            _isBusy.value = true
            val res = HisabBackupHelper.restoreFromJson(json, repository, profile)
            _isBusy.value = false
            _toastMessage.value = if (res.isSuccess) {
                "$successMsgPrefix (${res.getOrDefault(0)})"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Restore failed"
            }
        }
    }

    fun resetAllBusinessData(successMsg: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.resetAllData()
            _isBusy.value = false
            _toastMessage.value = if (res.isSuccess) successMsg else (res.exceptionOrNull()?.localizedMessage ?: "Reset failed")
        }
    }

    fun generateInsights(lang: String) {
        val summary = summaryState.value
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _aiInsightState.value = AiInsightUiState.Loading
            try {
                aiService.streamBusinessInsights(summary, products, lang).collect { text ->
                    _aiInsightState.value = if (text.isNotBlank()) {
                        AiInsightUiState.Success(text)
                    } else {
                        AiInsightUiState.Error("Model returned an empty insight.")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Insights timed out", e)
                _aiInsightState.value = AiInsightUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Insights failed", e)
                _aiInsightState.value = AiInsightUiState.Error(e.localizedMessage ?: "Failed to generate insights.")
            }
        }
    }

    fun generateAiImage(
        context: Context,
        prompt: String,
        size: AiImageSizeOption,
        aspectRatio: AiAspectRatioOption
    ) {
        viewModelScope.launch {
            _aiImageState.value = AiImageUiState.Loading
            try {
                val bitmap = aiService.generateProductOrPromoImage(prompt, size, aspectRatio)
                val savedPath = com.example.core.PrintAndExportUtils.saveBitmapToAppFiles(
                    context,
                    bitmap,
                    "ai_img_${size.label}_${System.currentTimeMillis()}.png"
                )
                _aiImageState.value = AiImageUiState.Success(bitmap, savedPath)
            } catch (e: TimeoutCancellationException) {
                _aiImageState.value = AiImageUiState.Error("Image generation timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI image generation failed", e)
                _aiImageState.value = AiImageUiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun generatePromoVideo(
        context: Context,
        photo: Bitmap,
        prompt: String,
        aspectRatio: VideoAspectRatio,
        lang: String
    ) {
        viewModelScope.launch {
            try {
                _aiVideoState.value = AiVideoUiState.Loading(
                    if (lang == "en") "Analyzing photo with Gemini..." else "Gemini দিয়ে ছবি বিশ্লেষণ হচ্ছে..."
                )
                val plan = aiService.planPromoVideoFromPhoto(photo, prompt, lang)

                _aiVideoState.value = AiVideoUiState.Loading(
                    if (lang == "en") "Rendering ${aspectRatio.label} MP4 video..." else "${aspectRatio.label} MP4 ভিডিও তৈরি হচ্ছে..."
                )
                val videoFile = PromoVideoEncoder.encodePromoVideo(context, photo, aspectRatio, plan)
                _aiVideoState.value = AiVideoUiState.Success(videoFile, plan, aspectRatio)
            } catch (e: TimeoutCancellationException) {
                _aiVideoState.value = AiVideoUiState.Error("Video planning timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Promo video generation failed", e)
                _aiVideoState.value = AiVideoUiState.Error(e.localizedMessage ?: "Failed to generate video.")
            }
        }
    }

    companion object {
        fun provideFactory(
            context: Context,
            databaseId: String,
            currentUserId: String,
            isCloudAuthenticated: Boolean,
            pendingRegistration: PendingRegistrationData? = null
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val dataSource: HisabDataSource = if (isCloudAuthenticated) {
                        HisabRepository(FirebaseFirestore.getInstance(databaseId))
                    } else {
                        LocalHisabRepository(context.applicationContext)
                    }
                    HisabViewModel(
                        repository = dataSource,
                        aiService = AiStudioService(),
                        currentUserId = currentUserId,
                        pendingRegistration = pendingRegistration
                    )
                }
            }
    }
}
