package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import kotlinx.coroutines.launch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderSource
import com.example.data.model.PaymentMethod
import com.example.data.model.ShopSettingsEntity
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoseDangerBg
import com.example.util.BengaliFormatters
import com.example.util.InvoicePrinter

private data class DraftProductRow(
    val id: Int,
    val name: String = "",
    val qty: String = "1",
    val price: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOrderDialog(
    onDismiss: () -> Unit,
    onSaveOrder: (
        customerName: String,
        phone: String,
        address: String,
        source: OrderSource,
        items: List<OrderItem>,
        deliveryCharge: Double,
        discount: Double,
        paymentMethod: PaymentMethod,
        advancePaid: Double
    ) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(OrderSource.FACEBOOK) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
    var deliveryChargeText by remember { mutableStateOf("60") }
    var discountText by remember { mutableStateOf("0") }
    var advancePaidText by remember { mutableStateOf("0") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var nextRowId by remember { mutableStateOf(2) }
    val productRows = remember { mutableStateListOf(DraftProductRow(id = 1)) }

    val subtotal = productRows.sumOf { row ->
        val q = row.qty.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val p = row.price.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        q * p
    }
    val deliveryCharge = deliveryChargeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val grandTotal = (subtotal + deliveryCharge - discount).coerceAtLeast(0.0)
    val advancePaid = advancePaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val dueAmount = (grandTotal - advancePaid).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldSoftBg)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "নতুন অর্ডার যোগ করুন",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = EmeraldDeep
                        )
                    }
                }

                // Scrollable Form
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        Surface(
                            color = RoseDangerBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = RoseDanger,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it; errorMessage = null },
                        label = { Text("কাস্টমারের নাম *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_customer_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMessage = null },
                        label = { Text("মোবাইল নম্বর *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_phone_input")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("ডেলিভারি ঠিকানা") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_address_input")
                    )

                    // Order Source
                    Text(
                        text = "অর্ডারের উৎস",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrderSource.entries.forEach { src ->
                            FilterChip(
                                selected = source == src,
                                onClick = { source = src },
                                label = { Text(src.labelBn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Dynamic Product Rows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "পণ্যের তালিকা *",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                productRows.add(DraftProductRow(id = nextRowId++))
                            },
                            modifier = Modifier.testTag("add_product_row_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "আরও পণ্য যোগ",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("আরও পণ্য যোগ")
                        }
                    }

                    productRows.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = row.name,
                                        onValueChange = {
                                            productRows[idx] = row.copy(name = it)
                                            errorMessage = null
                                        },
                                        label = { Text("পণ্যের নাম") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (productRows.size > 1) {
                                        IconButton(onClick = { productRows.removeAt(idx) }) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "পণ্য মুছুন",
                                                tint = RoseDanger
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = row.qty,
                                        onValueChange = { v ->
                                            productRows[idx] = row.copy(qty = v.filter { it.isDigit() })
                                        },
                                        label = { Text("পরিমাণ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.4f)
                                    )
                                    OutlinedTextField(
                                        value = row.price,
                                        onValueChange = { v ->
                                            productRows[idx] = row.copy(price = v.filter { it.isDigit() || it == '.' })
                                        },
                                        label = { Text("একক দর (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.6f)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Delivery Charge Quick Buttons + Input
                    Text(
                        text = "ডেলিভারি চার্জ",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = deliveryChargeText == "60",
                            onClick = { deliveryChargeText = "60" },
                            label = { Text("ঢাকা ৳৬০") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = deliveryChargeText == "120",
                            onClick = { deliveryChargeText = "120" },
                            label = { Text("বাইরে ৳১২০") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = deliveryChargeText == "0",
                            onClick = { deliveryChargeText = "0" },
                            label = { Text("ফ্রি ৳০") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = deliveryChargeText,
                            onValueChange = { v -> deliveryChargeText = v.filter { it.isDigit() || it == '.' } },
                            label = { Text("ডেলিভারি (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { v -> discountText = v.filter { it.isDigit() || it == '.' } },
                            label = { Text("ডিসকাউন্ট (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Payment Method
                    Text(
                        text = "পেমেন্ট মাধ্যম",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method.labelBn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = advancePaidText,
                            onValueChange = { v -> advancePaidText = v.filter { it.isDigit() || it == '.' } },
                            label = { Text("অ্যাডভান্স জমা (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { advancePaidText = grandTotal.toLong().toString() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ফুল পেইড")
                        }
                    }

                    // Live Auto-Calculated Summary Box
                    Surface(
                        color = EmeraldSoftBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryLine("সাবটোটাল", BengaliFormatters.formatTaka(subtotal))
                            SummaryLine("ডেলিভারি চার্জ", "+ ${BengaliFormatters.formatTaka(deliveryCharge)}")
                            if (discount > 0) {
                                SummaryLine("ডিসকাউন্ট", "- ${BengaliFormatters.formatTaka(discount)}")
                            }
                            HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.25f))
                            SummaryLine(
                                label = "সর্বমোট বিল",
                                value = BengaliFormatters.formatTaka(grandTotal),
                                bold = true,
                                valueColor = EmeraldDeep
                            )
                            SummaryLine(
                                label = "বাকি পরিমাণ",
                                value = BengaliFormatters.formatTaka(dueAmount),
                                bold = true,
                                valueColor = if (dueAmount > 0.01) RoseDanger else EmeraldPrimary
                            )
                        }
                    }
                }

                // Sticky Footer Actions
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val validItems = productRows.mapNotNull { row ->
                                val name = row.name.trim()
                                val qty = row.qty.toIntOrNull() ?: 0
                                val price = row.price.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && qty > 0 && price > 0.0) {
                                    OrderItem(name, qty, price)
                                } else null
                            }
                            when {
                                customerName.isBlank() -> errorMessage = "কাস্টমারের নাম লিখুন"
                                phone.isBlank() -> errorMessage = "মোবাইল নম্বর লিখুন"
                                validItems.isEmpty() -> errorMessage = "কমপক্ষে একটি সঠিক পণ্যের নাম ও দর দিন"
                                else -> onSaveOrder(
                                    customerName,
                                    phone,
                                    address,
                                    source,
                                    validItems,
                                    deliveryCharge,
                                    discount,
                                    paymentMethod,
                                    advancePaid
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("save_order_submit_button")
                    ) {
                        Text("অর্ডার সেভ করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun InvoicePreviewDialog(
    order: Order,
    shop: ShopSettingsEntity,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 740.dp)
                .testTag("invoice_preview_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldDeep)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "১-ক্লিক ইনভয়েস প্রিভিউ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = Color.White
                        )
                    }
                }

                // Printable Paper Preview
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Shop Branding Header
                    Surface(
                        color = EmeraldSoftBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ShopLogoAvatar(logoBase64 = shop.logoBase64, size = 54.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shop.shopName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                if (shop.slogan.isNotBlank()) {
                                    Text(
                                        text = shop.slogan,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldPrimary
                                    )
                                }
                                Text(
                                    text = "${shop.phone} • ${shop.address}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Invoice Metadata + PAID / DUE Stamp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ইনভয়েস #${order.id}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "তারিখ: ${BengaliFormatters.formatDateBn(order.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = order.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (order.address.isNotBlank()) {
                                Text(
                                    text = order.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Bold PAID / DUE Badge
                        val badgeColor = if (order.isPaid) EmeraldPrimary else RoseDanger
                        val badgeBg = if (order.isPaid) EmeraldSoftBg else RoseDangerBg
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, badgeColor)
                        ) {
                            Text(
                                text = if (order.isPaid) "PAID\nপরিশোধিত" else "DUE (বাকি)\n${BengaliFormatters.formatTaka(order.dueAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Itemized Table
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(EmeraldPrimary)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "পণ্যের বিবরণ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "সংখ্যা",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(46.dp)
                                )
                                Text(
                                    text = "মোট",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(78.dp)
                                )
                            }
                            order.items.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "দর: ${BengaliFormatters.formatTaka(item.unitPrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = BengaliFormatters.formatIntBn(item.quantity),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Text(
                                        text = BengaliFormatters.formatTaka(item.lineTotal),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(78.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Totals Breakdown
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SummaryLine("সাবটোটাল", BengaliFormatters.formatTaka(order.subtotal))
                            SummaryLine("ডেলিভারি চার্জ", BengaliFormatters.formatTaka(order.deliveryCharge))
                            if (order.discount > 0) {
                                SummaryLine("ডিসকাউন্ট", "- ${BengaliFormatters.formatTaka(order.discount)}")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            SummaryLine(
                                label = "সর্বমোট বিল",
                                value = BengaliFormatters.formatTaka(order.grandTotal),
                                bold = true
                            )
                            SummaryLine("অ্যাডভান্স / জমা", BengaliFormatters.formatTaka(order.paidAmount))
                            SummaryLine(
                                label = "মোট বাকি",
                                value = BengaliFormatters.formatTaka(order.dueAmount),
                                bold = true,
                                valueColor = if (order.dueAmount > 0.01) RoseDanger else EmeraldPrimary
                            )
                        }
                    }
                }

                // 1-Click Mobile-Friendly Export & Share Actions
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                var isExportingImage by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: Share Invoice Image & Save to Gallery
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = !isExportingImage,
                            onClick = {
                                isExportingImage = true
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.example.util.InvoiceImageExporter.shareInvoiceImage(context, order, shop)
                                    }
                                    isExportingImage = false
                                    if (!ok) onToast("ছবি শেয়ার করতে সমস্যা হয়েছে")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_share_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "ছবি শেয়ার করুন",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি শেয়ার", maxLines = 1)
                        }

                        OutlinedButton(
                            enabled = !isExportingImage,
                            onClick = {
                                isExportingImage = true
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.example.util.InvoiceImageExporter.saveInvoiceToGallery(context, order, shop)
                                    }
                                    isExportingImage = false
                                    if (ok) {
                                        onToast("ইনভয়েস ছবি গ্যালারিতে সেভ হয়েছে!")
                                    } else {
                                        onToast("ছবি সেভ করতে সমস্যা হয়েছে")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_save_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "ছবি সেভ করুন",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি সেভ", color = EmeraldPrimary, maxLines = 1)
                        }
                    }

                    // Row 2: Direct Send to Customer's WhatsApp
                    Button(
                        onClick = {
                            val opened = BengaliFormatters.openOrderWhatsApp(context, order, shop)
                            if (opened) {
                                onToast("WhatsApp খোলা হচ্ছে…")
                            } else {
                                val summary = BengaliFormatters.buildOrderWhatsAppSummary(order, shop)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("SmartHisab Invoice", summary))
                                onToast("WhatsApp পাওয়া যায়নি; অর্ডার টেক্সট কপি করা হয়েছে!")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.WhatsAppGreen),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_send_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "WhatsApp-এ পাঠান",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("WhatsApp-এ পাঠান")
                    }

                    // Row 3: Print / PDF & Copy Summary
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                InvoicePrinter.printOrSavePdf(
                                    context = context,
                                    order = order,
                                    shop = shop,
                                    onError = { onToast(it) }
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_print_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = "প্রিন্ট বা PDF সেভ",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("প্রিন্ট / PDF", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val summary = BengaliFormatters.buildOrderWhatsAppSummary(order, shop)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("SmartHisab Invoice", summary))
                                onToast("অর্ডার সামারি ক্লিপবোর্ডে কপি হয়েছে!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_copy_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "টেক্সট কপি করুন",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("টেক্সট কপি", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
