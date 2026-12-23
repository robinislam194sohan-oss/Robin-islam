package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.ExpenseEntity
import com.example.data.model.ManualDueEntity
import com.example.data.model.OrderEntity
import com.example.data.model.PaymentRecordEntity
import com.example.data.model.ShopSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartHisabDao {

    // Orders
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    suspend fun getAllOrdersSnapshot(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<OrderEntity>)

    @Query("UPDATE orders SET status = :status WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: String, status: String)

    @Query("UPDATE orders SET advancePaid = :newAdvancePaid WHERE id = :orderId")
    suspend fun updateOrderPaid(orderId: String, newAdvancePaid: Double)

    @Query("DELETE FROM orders WHERE id = :orderId")
    suspend fun deleteOrder(orderId: String)

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    suspend fun getAllExpensesSnapshot(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: String)

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    // Manual Dues
    @Query("SELECT * FROM manual_dues ORDER BY createdAtMillis DESC")
    fun observeManualDues(): Flow<List<ManualDueEntity>>

    @Query("SELECT * FROM manual_dues ORDER BY createdAtMillis DESC")
    suspend fun getAllManualDuesSnapshot(): List<ManualDueEntity>

    @Query("SELECT * FROM manual_dues WHERE id = :dueId LIMIT 1")
    suspend fun getManualDueById(dueId: String): ManualDueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertManualDue(due: ManualDueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertManualDues(dues: List<ManualDueEntity>)

    @Query("UPDATE manual_dues SET paidAmount = :newPaidAmount WHERE id = :dueId")
    suspend fun updateManualDuePaid(dueId: String, newPaidAmount: Double)

    @Query("DELETE FROM manual_dues WHERE id = :dueId")
    suspend fun deleteManualDue(dueId: String)

    @Query("DELETE FROM manual_dues")
    suspend fun clearManualDues()

    // Payment Records
    @Query("SELECT * FROM payment_records ORDER BY paidAtMillis DESC")
    fun observePayments(): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records ORDER BY paidAtMillis DESC")
    suspend fun getAllPaymentsSnapshot(): List<PaymentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: PaymentRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(payments: List<PaymentRecordEntity>)

    @Query("DELETE FROM payment_records")
    suspend fun clearPayments()

    // Shop Settings
    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    fun observeShopSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    suspend fun getShopSettingsSnapshot(): ShopSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopSettings(settings: ShopSettingsEntity)

    @Transaction
    suspend fun replaceAllData(
        settings: ShopSettingsEntity,
        orders: List<OrderEntity>,
        expenses: List<ExpenseEntity>,
        manualDues: List<ManualDueEntity>,
        payments: List<PaymentRecordEntity>
    ) {
        clearOrders()
        clearExpenses()
        clearManualDues()
        clearPayments()
        upsertShopSettings(settings.copy(id = 1, isSeeded = true))
        if (orders.isNotEmpty()) upsertOrders(orders)
        if (expenses.isNotEmpty()) upsertExpenses(expenses)
        if (manualDues.isNotEmpty()) upsertManualDues(manualDues)
        if (payments.isNotEmpty()) upsertPayments(payments)
    }

    @Transaction
    suspend fun clearBusinessDataKeepSettings() {
        clearOrders()
        clearExpenses()
        clearManualDues()
        clearPayments()
        val current = getShopSettingsSnapshot() ?: ShopSettingsEntity(isSeeded = true)
        upsertShopSettings(current.copy(id = 1, isSeeded = true))
    }
}
