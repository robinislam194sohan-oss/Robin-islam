package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

enum class OrderStatus(val labelBn: String) {
    PENDING("পেন্ডিং"),
    PACKING("প্যাকিং"),
    COURIER("কুরিয়ারে"),
    DELIVERED("ডেলিভারড"),
    CANCELLED("ক্যান্সেল");

    companion object {
        fun fromName(name: String): OrderStatus =
            entries.firstOrNull { it.name == name } ?: PENDING
    }
}

enum class OrderSource(val labelBn: String) {
    FACEBOOK("ফেসবুক"),
    WHATSAPP("হোয়াটসঅ্যাপ"),
    MESSENGER("মেসেঞ্জার"),
    OFFLINE("অফলাইন");

    companion object {
        fun fromName(name: String): OrderSource =
            entries.firstOrNull { it.name == name } ?: FACEBOOK
    }
}

enum class PaymentMethod(val labelBn: String) {
    COD("ক্যাশ অন ডেলিভারি"),
    BKASH("বিকাশ"),
    NAGAD("নগদ"),
    BANK("ব্যাংক");

    companion object {
        fun fromName(name: String): PaymentMethod =
            entries.firstOrNull { it.name == name } ?: COD
    }
}

enum class ExpenseCategory(val labelBn: String) {
    PRODUCT_PURCHASE("পণ্য ক্রয়"),
    FACEBOOK_BOOSTING("ফেসবুক বুস্টিং"),
    PACKAGING("প্যাকেজিং"),
    COURIER_CHARGE("কুরিয়ার চার্জ"),
    SHOP_RENT("দোকান ভাড়া"),
    OTHER("অন্যান্য");

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class TimeFilter(val labelBn: String) {
    TODAY("আজ"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    ALL("সব")
}

@JsonClass(generateAdapter = true)
data class OrderItem(
    val productName: String,
    val quantity: Int,
    val unitPrice: Double
) {
    val lineTotal: Double
        get() = (quantity * unitPrice).coerceAtLeast(0.0)
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val source: String,
    val itemsJson: String,
    val deliveryCharge: Double,
    val discount: Double,
    val paymentMethod: String,
    val advancePaid: Double,
    val status: String,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val amount: Double,
    val note: String,
    val dateMillis: Long
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "manual_dues")
data class ManualDueEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val phone: String,
    val note: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val createdAtMillis: Long
) {
    val remainingDue: Double
        get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "payment_records")
data class PaymentRecordEntity(
    @PrimaryKey val id: String,
    val referenceId: String,
    val referenceType: String, // "ORDER" or "MANUAL_DUE"
    val customerName: String,
    val amount: Double,
    val note: String,
    val paidAtMillis: Long
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "বাংলার ঐতিহ্য ফ্যাশন হাউস",
    val slogan: String = "মানসম্মত পণ্য, বিশ্বস্ত হোম ডেলিভারি",
    val phone: String = "01712-345678",
    val address: String = "বাড়ি ১৪, রোড ০৭, ধানমন্ডি, ঢাকা-১২০৫",
    val logoBase64: String? = null,
    val isSeeded: Boolean = false
)

/**
 * Rich UI-ready Order model with parsed product items and live financial calculations.
 */
data class Order(
    val id: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val source: OrderSource,
    val items: List<OrderItem>,
    val deliveryCharge: Double,
    val discount: Double,
    val paymentMethod: PaymentMethod,
    val advancePaid: Double,
    val status: OrderStatus,
    val createdAtMillis: Long
) {
    val subtotal: Double
        get() = items.sumOf { it.lineTotal }

    val grandTotal: Double
        get() = (subtotal + deliveryCharge - discount).coerceAtLeast(0.0)

    val paidAmount: Double
        get() = advancePaid.coerceAtLeast(0.0)

    val dueAmount: Double
        get() = if (status == OrderStatus.CANCELLED) 0.0 else (grandTotal - paidAmount).coerceAtLeast(0.0)

    val isPaid: Boolean
        get() = status != OrderStatus.CANCELLED && dueAmount <= 0.01
}

/**
 * Unified due item representing either an unpaid Order balance or a Manual Due entry.
 */
data class DueEntry(
    val id: String,
    val referenceId: String,
    val isOrder: Boolean,
    val customerName: String,
    val phone: String,
    val description: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingDue: Double,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long,
    val shopSettings: ShopSettingsEntity,
    val orders: List<OrderEntity>,
    val expenses: List<ExpenseEntity>,
    val manualDues: List<ManualDueEntity>,
    val payments: List<PaymentRecordEntity>
)
