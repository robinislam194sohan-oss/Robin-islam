package com.example.data.repository

import com.example.data.local.SmartHisabDao
import com.example.data.model.BackupPayload
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.model.ManualDueEntity
import com.example.data.model.Order
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItem
import com.example.data.model.OrderSource
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecordEntity
import com.example.data.model.ShopSettingsEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SmartHisabRepository(private val dao: SmartHisabDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val itemListType = Types.newParameterizedType(List::class.java, OrderItem::class.java)
    private val itemListAdapter = moshi.adapter<List<OrderItem>>(itemListType)
    private val backupAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    val orders: Flow<List<Order>> = dao.observeOrders().map { entities ->
        entities.map { it.toDomain() }
    }

    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()

    val manualDues: Flow<List<ManualDueEntity>> = dao.observeManualDues()

    val payments: Flow<List<PaymentRecordEntity>> = dao.observePayments()

    val shopSettings: Flow<ShopSettingsEntity> = dao.observeShopSettings().map {
        it ?: ShopSettingsEntity(isSeeded = true)
    }

    suspend fun seedDemoDataIfNeeded() {
        val existingSettings = dao.getShopSettingsSnapshot()
        if (existingSettings != null && existingSettings.isSeeded) return
        loadDemoData()
    }

    suspend fun loadDemoData() {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L

        val demoSettings = dao.getShopSettingsSnapshot()?.copy(isSeeded = true)
            ?: ShopSettingsEntity(
                id = 1,
                shopName = "বাংলার ঐতিহ্য ফ্যাশন হাউস",
                slogan = "মানসম্মত পণ্য, বিশ্বস্ত হোম ডেলিভারি",
                phone = "01712-345678",
                address = "বাড়ি ১৪, রোড ০৭, ধানমন্ডি, ঢাকা-১২০৫",
                logoBase64 = null,
                isSeeded = true
            )

        val demoOrders = listOf(
            OrderEntity(
                id = "SH-1005",
                customerName = "তানভীর আহমেদ",
                phone = "01711-223344",
                address = "সেকশন ১০, ব্লক সি, মিরপুর, ঢাকা",
                source = OrderSource.FACEBOOK.name,
                itemsJson = encodeItems(
                    listOf(OrderItem("প্রিমিয়াম কটন পাঞ্জাবি (আকাশি)", 2, 1450.0))
                ),
                deliveryCharge = 60.0,
                discount = 100.0,
                paymentMethod = PaymentMethod.BKASH.name,
                advancePaid = 1500.0,
                status = OrderStatus.PENDING.name,
                createdAtMillis = now - 2L * 60L * 60L * 1000L
            ),
            OrderEntity(
                id = "SH-1004",
                customerName = "নুসরাত জাহান মিম",
                phone = "01819-556677",
                address = "রোড ১২, সেক্টর ৭, উত্তরা, ঢাকা",
                source = OrderSource.MESSENGER.name,
                itemsJson = encodeItems(
                    listOf(
                        OrderItem("হাফ সিল্ক জামদানি শাড়ি", 1, 3200.0),
                        OrderItem("ম্যাচিং কাতান ব্লাউজ পিস", 1, 450.0)
                    )
                ),
                deliveryCharge = 60.0,
                discount = 0.0,
                paymentMethod = PaymentMethod.NAGAD.name,
                advancePaid = 3710.0,
                status = OrderStatus.DELIVERED.name,
                createdAtMillis = now - 5L * 60L * 60L * 1000L
            ),
            OrderEntity(
                id = "SH-1003",
                customerName = "রাফিউজ্জামান সাকিব",
                phone = "01912-889900",
                address = "জয়নগর, চকবাজার, চট্টগ্রাম",
                source = OrderSource.WHATSAPP.name,
                itemsJson = encodeItems(
                    listOf(
                        OrderItem("আল্ট্রা স্মার্টওয়াচ প্রো ম্যাক্স", 1, 2100.0),
                        OrderItem("সিলিকন এক্সট্রা স্ট্র্যাপ", 1, 250.0)
                    )
                ),
                deliveryCharge = 120.0,
                discount = 70.0,
                paymentMethod = PaymentMethod.COD.name,
                advancePaid = 500.0,
                status = OrderStatus.COURIER.name,
                createdAtMillis = now - 1L * dayMs
            ),
            OrderEntity(
                id = "SH-1002",
                customerName = "ফারহানা আক্তার",
                phone = "01675-334455",
                address = "জিন্দাবাজার রোড, সিলেট",
                source = OrderSource.FACEBOOK.name,
                itemsJson = encodeItems(
                    listOf(OrderItem("কোরিয়ান গ্লো সিরাম ও কসমেটিকস সেট", 2, 950.0))
                ),
                deliveryCharge = 120.0,
                discount = 0.0,
                paymentMethod = PaymentMethod.BKASH.name,
                advancePaid = 2020.0,
                status = OrderStatus.DELIVERED.name,
                createdAtMillis = now - 3L * dayMs
            ),
            OrderEntity(
                id = "SH-1001",
                customerName = "মাহবুবুর রহমান",
                phone = "01552-778899",
                address = "সাহেব বাজার জিরো পয়েন্ট, রাজশাহী",
                source = OrderSource.OFFLINE.name,
                itemsJson = encodeItems(
                    listOf(OrderItem("জেনুইন লেদার ওয়ালেট ও বেল্ট কম্বো", 1, 1650.0))
                ),
                deliveryCharge = 0.0,
                discount = 50.0,
                paymentMethod = PaymentMethod.COD.name,
                advancePaid = 1600.0,
                status = OrderStatus.PACKING.name,
                createdAtMillis = now - 5L * dayMs
            )
        )

        val demoExpenses = listOf(
            ExpenseEntity(
                id = "EXP-101",
                category = ExpenseCategory.FACEBOOK_BOOSTING.name,
                amount = 1200.0,
                note = "পাঞ্জাবি ও জামদানি ফেসবুক বুস্ট ক্যাম্পেইন",
                dateMillis = now - 3L * 60L * 60L * 1000L
            ),
            ExpenseEntity(
                id = "EXP-102",
                category = ExpenseCategory.PACKAGING.name,
                amount = 450.0,
                note = "পলিব্যাগ, গিফট বক্স ও ব্র্যান্ডেড স্টিকার",
                dateMillis = now - 1L * dayMs
            ),
            ExpenseEntity(
                id = "EXP-103",
                category = ExpenseCategory.PRODUCT_PURCHASE.name,
                amount = 3500.0,
                note = "পাইকারি স্মার্টওয়াচ ও কসমেটিকস স্টক ক্রয়",
                dateMillis = now - 2L * dayMs
            ),
            ExpenseEntity(
                id = "EXP-104",
                category = ExpenseCategory.COURIER_CHARGE.name,
                amount = 680.0,
                note = "স্টেডফাস্ট ও পাঠাও কুরিয়ার ডেলিভারি বিল",
                dateMillis = now - 4L * dayMs
            )
        )

        val demoDues = listOf(
            ManualDueEntity(
                id = "DUE-201",
                customerName = "কামরুল হাসান",
                phone = "01720-667788",
                note = "পাইকারি পাঞ্জাবি অর্ডার (বাকি হিসাব)",
                totalAmount = 4500.0,
                paidAmount = 2000.0,
                createdAtMillis = now - 2L * dayMs
            ),
            ManualDueEntity(
                id = "DUE-202",
                customerName = "শামীমা নাসরিন",
                phone = "01841-990011",
                note = "কসমেটিকস ও শাড়ি পার্সেল বাকি",
                totalAmount = 1800.0,
                paidAmount = 600.0,
                createdAtMillis = now - 4L * dayMs
            )
        )

        dao.replaceAllData(
            settings = demoSettings,
            orders = demoOrders,
            expenses = demoExpenses,
            manualDues = demoDues,
            payments = emptyList()
        )
    }

    suspend fun addOrder(
        customerName: String,
        phone: String,
        address: String,
        source: OrderSource,
        items: List<OrderItem>,
        deliveryCharge: Double,
        discount: Double,
        paymentMethod: PaymentMethod,
        advancePaid: Double
    ): Order {
        val existing = dao.getAllOrdersSnapshot()
        val maxNum = existing.mapNotNull { it.id.removePrefix("SH-").toIntOrNull() }.maxOrNull() ?: 1000
        val newId = "SH-${maxNum + 1}"
        val entity = OrderEntity(
            id = newId,
            customerName = customerName.trim(),
            phone = phone.trim(),
            address = address.trim(),
            source = source.name,
            itemsJson = encodeItems(items),
            deliveryCharge = deliveryCharge.coerceAtLeast(0.0),
            discount = discount.coerceAtLeast(0.0),
            paymentMethod = paymentMethod.name,
            advancePaid = advancePaid.coerceAtLeast(0.0),
            status = OrderStatus.PENDING.name,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertOrder(entity)
        return entity.toDomain()
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus) {
        val existing = dao.getOrderById(orderId) ?: return
        // If marked delivered and COD with remaining balance, keep advancePaid accurate unless user collects payment
        dao.updateOrderStatus(orderId, status.name)
    }

    suspend fun deleteOrder(orderId: String) {
        dao.deleteOrder(orderId)
    }

    suspend fun addExpense(
        category: ExpenseCategory,
        amount: Double,
        note: String,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        val entity = ExpenseEntity(
            id = "EXP-${UUID.randomUUID().toString().take(6).uppercase()}",
            category = category.name,
            amount = amount.coerceAtLeast(0.0),
            note = note.trim(),
            dateMillis = dateMillis
        )
        dao.upsertExpense(entity)
    }

    suspend fun deleteExpense(expenseId: String) {
        dao.deleteExpense(expenseId)
    }

    suspend fun addManualDue(
        customerName: String,
        phone: String,
        note: String,
        totalAmount: Double,
        paidAmount: Double = 0.0
    ) {
        val entity = ManualDueEntity(
            id = "DUE-${UUID.randomUUID().toString().take(6).uppercase()}",
            customerName = customerName.trim(),
            phone = phone.trim(),
            note = note.trim(),
            totalAmount = totalAmount.coerceAtLeast(0.0),
            paidAmount = paidAmount.coerceAtLeast(0.0),
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertManualDue(entity)
    }

    suspend fun collectPayment(
        referenceId: String,
        isOrder: Boolean,
        amount: Double,
        note: String
    ) {
        val cleanAmount = amount.coerceAtLeast(0.0)
        if (cleanAmount <= 0.0) return

        if (isOrder) {
            val orderEntity = dao.getOrderById(referenceId) ?: return
            val order = orderEntity.toDomain()
            val updatedPaid = (order.paidAmount + cleanAmount).coerceAtMost(order.grandTotal)
            dao.updateOrderPaid(referenceId, updatedPaid)
            dao.upsertPayment(
                PaymentRecordEntity(
                    id = "PAY-${UUID.randomUUID().toString().take(6).uppercase()}",
                    referenceId = referenceId,
                    referenceType = "ORDER",
                    customerName = order.customerName,
                    amount = cleanAmount,
                    note = note.ifBlank { "অর্ডার #$referenceId এর বাকি আদায়" },
                    paidAtMillis = System.currentTimeMillis()
                )
            )
        } else {
            val due = dao.getManualDueById(referenceId) ?: return
            val updatedPaid = (due.paidAmount + cleanAmount).coerceAtMost(due.totalAmount)
            dao.updateManualDuePaid(referenceId, updatedPaid)
            dao.upsertPayment(
                PaymentRecordEntity(
                    id = "PAY-${UUID.randomUUID().toString().take(6).uppercase()}",
                    referenceId = referenceId,
                    referenceType = "MANUAL_DUE",
                    customerName = due.customerName,
                    amount = cleanAmount,
                    note = note.ifBlank { "বাকি খাতা থেকে টাকা আদায়" },
                    paidAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveShopSettings(
        shopName: String,
        slogan: String,
        phone: String,
        address: String,
        logoBase64: String?
    ) {
        dao.upsertShopSettings(
            ShopSettingsEntity(
                id = 1,
                shopName = shopName.trim().ifBlank { "স্মার্ট হিসাব শপ" },
                slogan = slogan.trim(),
                phone = phone.trim(),
                address = address.trim(),
                logoBase64 = logoBase64,
                isSeeded = true
            )
        )
    }

    suspend fun clearAllBusinessData() {
        dao.clearBusinessDataKeepSettings()
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            version = 1,
            exportedAtMillis = System.currentTimeMillis(),
            shopSettings = dao.getShopSettingsSnapshot() ?: ShopSettingsEntity(isSeeded = true),
            orders = dao.getAllOrdersSnapshot(),
            expenses = dao.getAllExpensesSnapshot(),
            manualDues = dao.getAllManualDuesSnapshot(),
            payments = dao.getAllPaymentsSnapshot()
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(json: String): Boolean {
        val parsed = runCatching { backupAdapter.fromJson(json) }.getOrNull() ?: return false
        dao.replaceAllData(
            settings = parsed.shopSettings.copy(id = 1, isSeeded = true),
            orders = parsed.orders,
            expenses = parsed.expenses,
            manualDues = parsed.manualDues,
            payments = parsed.payments
        )
        return true
    }

    private fun encodeItems(items: List<OrderItem>): String =
        itemListAdapter.toJson(items)

    private fun decodeItems(json: String): List<OrderItem> =
        runCatching { itemListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    private fun OrderEntity.toDomain(): Order = Order(
        id = id,
        customerName = customerName,
        phone = phone,
        address = address,
        source = OrderSource.fromName(source),
        items = decodeItems(itemsJson),
        deliveryCharge = deliveryCharge,
        discount = discount,
        paymentMethod = PaymentMethod.fromName(paymentMethod),
        advancePaid = advancePaid,
        status = OrderStatus.fromName(status),
        createdAtMillis = createdAtMillis
    )
}
