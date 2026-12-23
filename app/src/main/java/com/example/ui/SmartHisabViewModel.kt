package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SmartHisabDatabase
import com.example.data.model.DueEntry
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.model.ManualDueEntity
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderSource
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.TimeFilter
import com.example.data.repository.SmartHisabRepository
import com.example.util.BengaliFormatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String, val labelBn: String) {
    DASHBOARD("dashboard", "ড্যাশবোর্ড"),
    ORDERS("orders", "অর্ডার"),
    FINANCE("finance", "আয়-খরচ"),
    DUES("dues", "বাকি খাতা"),
    SETTINGS("settings", "সেটিংস")
}

data class DailyChartPoint(
    val dayLabelBn: String,
    val sales: Double,
    val expense: Double,
    val isToday: Boolean
)

data class IncomeEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val dateMillis: Long
)

data class SmartHisabUiState(
    val orders: List<Order> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val manualDues: List<ManualDueEntity> = emptyList(),
    val payments: List<PaymentRecordEntity> = emptyList(),
    val shopSettings: ShopSettingsEntity = ShopSettingsEntity(),
    val dueEntries: List<DueEntry> = emptyList(),
    val todaySales: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfit: Double = 0.0,
    val totalDue: Double = 0.0,
    val chart7Days: List<DailyChartPoint> = emptyList(),
    val isReady: Boolean = false
)

class SmartHisabViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmartHisabRepository(
        SmartHisabDatabase.getInstance(application).dao()
    )

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _showNewOrderDialog = MutableStateFlow(false)
    val showNewOrderDialog: StateFlow<Boolean> = _showNewOrderDialog.asStateFlow()

    private val _showAddExpenseDialog = MutableStateFlow(false)
    val showAddExpenseDialog: StateFlow<Boolean> = _showAddExpenseDialog.asStateFlow()

    private val _invoicePreviewOrder = MutableStateFlow<Order?>(null)
    val invoicePreviewOrder: StateFlow<Order?> = _invoicePreviewOrder.asStateFlow()

    val uiState: StateFlow<SmartHisabUiState> = combine(
        repository.orders,
        repository.expenses,
        repository.manualDues,
        repository.payments,
        repository.shopSettings
    ) { orders, expenses, manualDues, payments, settings ->
        buildUiState(orders, expenses, manualDues, payments, settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SmartHisabUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedDemoDataIfNeeded()
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openNewOrderDialog() {
        _showNewOrderDialog.value = true
    }

    fun closeNewOrderDialog() {
        _showNewOrderDialog.value = false
    }

    fun openAddExpenseDialog() {
        _showAddExpenseDialog.value = true
    }

    fun closeAddExpenseDialog() {
        _showAddExpenseDialog.value = false
    }

    fun openInvoicePreview(order: Order) {
        _invoicePreviewOrder.value = order
    }

    fun closeInvoicePreview() {
        _invoicePreviewOrder.value = null
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun createOrder(
        customerName: String,
        phone: String,
        address: String,
        source: OrderSource,
        items: List<OrderItem>,
        deliveryCharge: Double,
        discount: Double,
        paymentMethod: PaymentMethod,
        advancePaid: Double
    ) {
        viewModelScope.launch {
            val saved = repository.addOrder(
                customerName = customerName,
                phone = phone,
                address = address,
                source = source,
                items = items,
                deliveryCharge = deliveryCharge,
                discount = discount,
                paymentMethod = paymentMethod,
                advancePaid = advancePaid
            )
            _showNewOrderDialog.value = false
            _toastEvents.tryEmit("অর্ডার #${saved.id} সফলভাবে সেভ হয়েছে!")
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
            _toastEvents.tryEmit("অর্ডার #$orderId স্ট্যাটাস '${status.labelBn}' করা হয়েছে")
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId)
            if (_invoicePreviewOrder.value?.id == orderId) {
                _invoicePreviewOrder.value = null
            }
            _toastEvents.tryEmit("অর্ডার #$orderId মুছে ফেলা হয়েছে")
        }
    }

    fun addExpense(category: ExpenseCategory, amount: Double, note: String, dateMillis: Long) {
        viewModelScope.launch {
            repository.addExpense(category, amount, note, dateMillis)
            _showAddExpenseDialog.value = false
            _toastEvents.tryEmit("খরচ সফলভাবে যোগ হয়েছে!")
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            _toastEvents.tryEmit("খরচটি মুছে ফেলা হয়েছে")
        }
    }

    fun addManualDue(
        customerName: String,
        phone: String,
        note: String,
        totalAmount: Double,
        paidAmount: Double
    ) {
        viewModelScope.launch {
            repository.addManualDue(customerName, phone, note, totalAmount, paidAmount)
            _toastEvents.tryEmit("বাকি হিসাব সফলভাবে যোগ হয়েছে!")
        }
    }

    fun collectDuePayment(entry: DueEntry, amount: Double, note: String) {
        viewModelScope.launch {
            repository.collectPayment(
                referenceId = entry.referenceId,
                isOrder = entry.isOrder,
                amount = amount,
                note = note
            )
            _toastEvents.tryEmit("${entry.customerName}-এর ${BengaliFormatters.formatTaka(amount)} জমা নেওয়া হয়েছে!")
        }
    }

    fun saveShopSettings(
        shopName: String,
        slogan: String,
        phone: String,
        address: String,
        logoBase64: String?
    ) {
        viewModelScope.launch {
            repository.saveShopSettings(shopName, slogan, phone, address, logoBase64)
            _toastEvents.tryEmit("দোকানের সেটিংস সফলভাবে সেভ হয়েছে!")
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearAllBusinessData()
            _toastEvents.tryEmit("সব ডেমো ডেটা মুছে ফেলা হয়েছে। এখন আপনার ব্যবসার হিসাব শুরু করুন!")
        }
    }

    fun restoreDemoData() {
        viewModelScope.launch {
            repository.loadDemoData()
            _toastEvents.tryEmit("নমুনা ডেমো ডেটা পুনরায় লোড করা হয়েছে!")
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val ok = repository.importBackupJson(json)
            if (ok) {
                _toastEvents.tryEmit("ব্যাকআপ থেকে সব ডেটা সফলভাবে রিস্টোর হয়েছে!")
            } else {
                _toastEvents.tryEmit("দুঃখিত! ব্যাকআপ ফাইলটি সঠিক নয়।")
            }
        }
    }

    fun filteredFinanceData(filter: TimeFilter): Triple<List<IncomeEntry>, List<ExpenseEntity>, Double> {
        val state = uiState.value
        val cutoff = when (filter) {
            TimeFilter.TODAY -> BengaliFormatters.startOfDayMillis(0)
            TimeFilter.THIS_WEEK -> BengaliFormatters.startOfDayMillis(6)
            TimeFilter.THIS_MONTH -> BengaliFormatters.startOfMonthMillis()
            TimeFilter.ALL -> 0L
        }

        val incomeList = buildList {
            state.orders
                .filter { it.status != OrderStatus.CANCELLED && it.createdAtMillis >= cutoff }
                .forEach { order ->
                    val recognized = if (order.status == OrderStatus.DELIVERED) {
                        order.grandTotal
                    } else {
                        order.paidAmount
                    }
                    if (recognized > 0.0) {
                        add(
                            IncomeEntry(
                                id = order.id,
                                title = "${order.customerName} (#${order.id})",
                                subtitle = "${order.status.labelBn} • ${order.paymentMethod.labelBn}",
                                amount = recognized,
                                dateMillis = order.createdAtMillis
                            )
                        )
                    }
                }
            state.manualDues
                .filter { it.paidAmount > 0.0 && it.createdAtMillis >= cutoff }
                .forEach { due ->
                    add(
                        IncomeEntry(
                            id = due.id,
                            title = "${due.customerName} (বাকি আদায়)",
                            subtitle = due.note.ifBlank { "বাকি খাতা জমা" },
                            amount = due.paidAmount,
                            dateMillis = due.createdAtMillis
                        )
                    )
                }
        }.sortedByDescending { it.dateMillis }

        val expenseList = state.expenses.filter { it.dateMillis >= cutoff }
        val net = incomeList.sumOf { it.amount } - expenseList.sumOf { it.amount }
        return Triple(incomeList, expenseList, net)
    }

    private fun buildUiState(
        orders: List<Order>,
        expenses: List<ExpenseEntity>,
        manualDues: List<ManualDueEntity>,
        payments: List<PaymentRecordEntity>,
        settings: ShopSettingsEntity
    ): SmartHisabUiState {
        val todayStart = BengaliFormatters.startOfDayMillis(0)
        val activeOrders = orders.filter { it.status != OrderStatus.CANCELLED }

        val todaySales = activeOrders
            .filter { it.createdAtMillis >= todayStart }
            .sumOf { it.grandTotal }

        val orderRecognizedIncome = activeOrders.sumOf { order ->
            if (order.status == OrderStatus.DELIVERED) order.grandTotal else order.paidAmount
        }
        val manualDuePaidIncome = manualDues.sumOf { it.paidAmount }
        val totalIncome = orderRecognizedIncome + manualDuePaidIncome
        val totalExpense = expenses.sumOf { it.amount }
        val netProfit = totalIncome - totalExpense

        val orderDues = activeOrders
            .filter { it.dueAmount > 0.01 }
            .map { order ->
                DueEntry(
                    id = "ORD_${order.id}",
                    referenceId = order.id,
                    isOrder = true,
                    customerName = order.customerName,
                    phone = order.phone,
                    description = "অর্ডার #${order.id} (${order.items.firstOrNull()?.productName.orEmpty()})",
                    totalAmount = order.grandTotal,
                    paidAmount = order.paidAmount,
                    remainingDue = order.dueAmount,
                    createdAtMillis = order.createdAtMillis
                )
            }

        val manualDueEntries = manualDues
            .filter { it.remainingDue > 0.01 }
            .map { due ->
                DueEntry(
                    id = "MAN_${due.id}",
                    referenceId = due.id,
                    isOrder = false,
                    customerName = due.customerName,
                    phone = due.phone,
                    description = due.note.ifBlank { "বাকি হিসাব" },
                    totalAmount = due.totalAmount,
                    paidAmount = due.paidAmount,
                    remainingDue = due.remainingDue,
                    createdAtMillis = due.createdAtMillis
                )
            }

        val allDueEntries = (orderDues + manualDueEntries).sortedByDescending { it.createdAtMillis }
        val totalDue = allDueEntries.sumOf { it.remainingDue }

        val dayMs = 24L * 60L * 60L * 1000L
        val chart7Days = (6 downTo 0).map { daysAgo ->
            val dayStart = BengaliFormatters.startOfDayMillis(daysAgo)
            val dayEnd = dayStart + dayMs
            val daySales = activeOrders
                .filter { it.createdAtMillis in dayStart until dayEnd }
                .sumOf { it.grandTotal }
            val dayExpense = expenses
                .filter { it.dateMillis in dayStart until dayEnd }
                .sumOf { it.amount }
            DailyChartPoint(
                dayLabelBn = if (daysAgo == 0) "আজ" else BengaliFormatters.formatShortDayBn(dayStart),
                sales = daySales,
                expense = dayExpense,
                isToday = daysAgo == 0
            )
        }

        // Keep invoice preview updated if payment/status changed while open
        val currentPreview = _invoicePreviewOrder.value
        if (currentPreview != null) {
            orders.firstOrNull { it.id == currentPreview.id }?.let { updated ->
                if (updated != currentPreview) {
                    _invoicePreviewOrder.value = updated
                }
            }
        }

        return SmartHisabUiState(
            orders = orders,
            expenses = expenses,
            manualDues = manualDues,
            payments = payments,
            shopSettings = settings,
            dueEntries = allDueEntries,
            todaySales = todaySales,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netProfit = netProfit,
            totalDue = totalDue,
            chart7Days = chart7Days,
            isReady = true
        )
    }
}
