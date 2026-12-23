package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.Order
import com.example.data.model.ShopSettingsEntity
import java.io.ByteArrayOutputStream
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object BengaliFormatters {

    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val bnMonths = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val bnWeekdaysShort = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatIntBn(value: Int): String = toBengaliDigits(value.toString())

    /**
     * Formats Bangladeshi Taka with standard grouping (e.g., ৳১,২৪,৫০০ or ৳৩,২৫০).
     */
    fun formatTaka(amount: Double): String {
        val negative = amount < 0
        val rounded = kotlin.math.abs(amount).roundToLong()
        val raw = rounded.toString()
        val formatted = if (raw.length <= 3) {
            raw
        } else {
            val last3 = raw.takeLast(3)
            val rest = raw.dropLast(3)
            val groupedRest = buildString {
                var idx = rest.length
                val chunks = mutableListOf<String>()
                while (idx > 0) {
                    val start = (idx - 2).coerceAtLeast(0)
                    chunks.add(0, rest.substring(start, idx))
                    idx = start
                }
                append(chunks.joinToString(","))
            }
            "$groupedRest,$last3"
        }
        val sign = if (negative) "-" else ""
        return "${sign}৳${toBengaliDigits(formatted)}"
    }

    fun formatCompactTaka(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        return when {
            absVal >= 100000 -> {
                val df = DecimalFormat("0.#")
                "৳${toBengaliDigits(df.format(amount / 100000.0))}ল"
            }
            absVal >= 1000 -> {
                val df = DecimalFormat("0.#")
                "৳${toBengaliDigits(df.format(amount / 1000.0))}হ"
            }
            else -> formatTaka(amount)
        }
    }

    fun formatDateBn(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = bnMonths[cal.get(Calendar.MONTH)]
        val year = toBengaliDigits(cal.get(Calendar.YEAR).toString())
        return "$day $month $year"
    }

    fun formatShortDayBn(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
        return bnWeekdaysShort[dow.coerceIn(0, 6)]
    }

    fun startOfDayMillis(daysAgo: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }.timeInMillis
    }

    fun startOfMonthMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun buildOrderWhatsAppSummary(order: Order, shop: ShopSettingsEntity): String {
        val itemsText = order.items.mapIndexed { idx, item ->
            "${formatIntBn(idx + 1)}. ${item.productName} × ${formatIntBn(item.quantity)} = ${formatTaka(item.lineTotal)}"
        }.joinToString("\n")

        val statusBadge = if (order.isPaid) "পরিশোধিত (PAID)" else "বাকি: ${formatTaka(order.dueAmount)}"

        return buildString {
            appendLine("🛍️ *${shop.shopName}*")
            if (shop.slogan.isNotBlank()) appendLine("_${shop.slogan}_")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🧾 ইনভয়েস নং: *${order.id}*")
            appendLine("📅 তারিখ: ${formatDateBn(order.createdAtMillis)}")
            appendLine("👤 কাস্টমার: ${order.customerName}")
            appendLine("📞 ফোন: ${order.phone}")
            appendLine("📍 ঠিকানা: ${order.address}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("📦 *পণ্যের বিবরণ:*")
            appendLine(itemsText)
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("সাবটোটাল: ${formatTaka(order.subtotal)}")
            if (order.deliveryCharge > 0) appendLine("ডেলিভারি চার্জ: ${formatTaka(order.deliveryCharge)}")
            if (order.discount > 0) appendLine("ডিসকাউন্ট: -${formatTaka(order.discount)}")
            appendLine("*সর্বমোট বিল: ${formatTaka(order.grandTotal)}*")
            appendLine("অ্যাডভান্স জমা: ${formatTaka(order.paidAmount)}")
            appendLine("💳 স্ট্যাটাস: *$statusBadge*")
            appendLine("━━━━━━━━━━━━━━━")
            append("ধন্যবাদ! যেকোনো প্রয়োজনে কল করুন: ${shop.phone}")
        }
    }

    fun buildDueReminderWhatsAppUrl(
        customerName: String,
        phone: String,
        dueAmount: Double,
        shopName: String
    ): String {
        val digitsOnly = phone.filter { it.isDigit() }
        val intlPhone = when {
            digitsOnly.startsWith("880") -> digitsOnly
            digitsOnly.startsWith("0") -> "88$digitsOnly"
            digitsOnly.isNotEmpty() -> "880$digitsOnly"
            else -> ""
        }
        val message = "আসসালামু আলাইকুম $customerName, \"$shopName\" থেকে জানাচ্ছি যে আপনার কাছে আমাদের ${formatTaka(dueAmount)} বাকি রয়েছে। অনুগ্রহ করে সুবিধামতো সময়ে পরিশোধ করার অনুরোধ রইলো। ধন্যবাদ!"
        val encoded = Uri.encode(message)
        return if (intlPhone.isNotEmpty()) {
            "https://wa.me/$intlPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
    }

    fun openWhatsAppReminder(
        context: Context,
        customerName: String,
        phone: String,
        dueAmount: Double,
        shopName: String
    ): Boolean {
        return runCatching {
            val url = buildDueReminderWhatsAppUrl(customerName, phone, dueAmount, shopName)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openOrderWhatsApp(
        context: Context,
        order: Order,
        shop: ShopSettingsEntity
    ): Boolean {
        return runCatching {
            val digitsOnly = order.phone.filter { it.isDigit() }
            val intlPhone = when {
                digitsOnly.startsWith("880") -> digitsOnly
                digitsOnly.startsWith("0") -> "88$digitsOnly"
                digitsOnly.isNotEmpty() -> "880$digitsOnly"
                else -> ""
            }
            val summary = buildOrderWhatsAppSummary(order, shop)
            val encoded = Uri.encode(summary)
            val url = if (intlPhone.isNotEmpty()) {
                "https://wa.me/$intlPhone?text=$encoded"
            } else {
                "https://wa.me/?text=$encoded"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun encodeUriToBase64Logo(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val original = BitmapFactory.decodeStream(stream) ?: return null
                val maxSize = 280
                val scale = minOf(
                    maxSize.toFloat() / original.width.coerceAtLeast(1),
                    maxSize.toFloat() / original.height.coerceAtLeast(1),
                    1f
                )
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)
                val out = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.PNG, 90, out)
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
        }.getOrNull()
    }
}
