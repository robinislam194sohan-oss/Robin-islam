package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Order
import com.example.data.model.ShopSettingsEntity
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a crisp, print-grade Bengali invoice PNG using Android Canvas + Hind Siliguri font,
 * and exports it via Android native Share Sheet (FileProvider) or saves directly to the Gallery.
 */
object InvoiceImageExporter {

    private const val WIDTH = 1080
    private const val PADDING = 48

    fun renderInvoiceBitmap(
        context: Context,
        order: Order,
        shop: ShopSettingsEntity
    ): Bitmap {
        val baseTypeface = ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        // Pre-calculate dynamic height based on item rows
        val itemCount = order.items.size.coerceAtLeast(1)
        val estimatedHeight = 960 + (itemCount * 96) + 120

        val bitmap = Bitmap.createBitmap(WIDTH, estimatedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val emerald = Color.parseColor("#059669")
        val emeraldDeep = Color.parseColor("#064E3B")
        val emeraldSoft = Color.parseColor("#ECFDF5")
        val slateBorder = Color.parseColor("#E2E8F0")
        val slateBg = Color.parseColor("#F8FAFC")
        val textPrimary = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#475569")
        val rose = Color.parseColor("#DC2626")
        val roseBg = Color.parseColor("#FEF2F2")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }

        // Top Emerald Accent Banner
        fillPaint.color = emeraldSoft
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), 240f, fillPaint)
        fillPaint.color = emerald
        canvas.drawRect(0f, 234f, WIDTH.toFloat(), 240f, fillPaint)

        // Shop Logo
        val logoSize = 128
        val logoLeft = PADDING.toFloat()
        val logoTop = 52f
        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)

        val logoBitmap = BengaliFormatters.decodeBase64Bitmap(shop.logoBase64)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_default_shop_logo_1797771105165)

        if (logoBitmap != null) {
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(logoRect, 24f, 24f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(
                logoBitmap,
                Rect(0, 0, logoBitmap.width, logoBitmap.height),
                logoRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restoreToCount(saveCount)
            strokePaint.color = emerald
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(logoRect, 24f, 24f, strokePaint)
        }

        // Shop Name, Slogan, Phone & Address
        val shopTextX = logoLeft + logoSize + 28f
        val shopNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 42f
            color = emeraldDeep
        }
        val sloganPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 26f
            color = emerald
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 24f
            color = textMuted
        }

        canvas.drawText(shop.shopName, shopTextX, 98f, shopNamePaint)
        if (shop.slogan.isNotBlank()) {
            canvas.drawText(shop.slogan, shopTextX, 136f, sloganPaint)
        }
        canvas.drawText("ফোন: ${shop.phone}", shopTextX, 174f, metaPaint)
        if (shop.address.isNotBlank()) {
            drawSingleLineEllipsized(canvas, shop.address, shopTextX, 208f, WIDTH - shopTextX - 240f, metaPaint)
        }

        // Top-right Invoice Label
        val rightAlignBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 36f
            color = emerald
            textAlign = Paint.Align.RIGHT
        }
        val rightAlignSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 28f
            color = textPrimary
            textAlign = Paint.Align.RIGHT
        }
        val rightAlignDate = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 23f
            color = textMuted
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("ইনভয়েস", (WIDTH - PADDING).toFloat(), 96f, rightAlignBold)
        canvas.drawText("#${order.id}", (WIDTH - PADDING).toFloat(), 138f, rightAlignSub)
        canvas.drawText(BengaliFormatters.formatDateBn(order.createdAtMillis), (WIDTH - PADDING).toFloat(), 174f, rightAlignDate)

        // Customer Card
        var cursorY = 276f
        val customerBox = RectF(PADDING.toFloat(), cursorY, (WIDTH - PADDING).toFloat(), cursorY + 196f)
        fillPaint.color = slateBg
        canvas.drawRoundRect(customerBox, 22f, 22f, fillPaint)
        strokePaint.color = slateBorder
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(customerBox, 22f, 22f, strokePaint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 22f
            color = textMuted
        }
        val customerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 34f
            color = textPrimary
        }

        val cLeft = PADDING + 26f
        canvas.drawText("কাস্টমারের তথ্য", cLeft, cursorY + 38f, labelPaint)
        canvas.drawText(order.customerName, cLeft, cursorY + 80f, customerTitlePaint)
        canvas.drawText("ফোন: ${order.phone}  •  পেমেন্ট: ${order.paymentMethod.labelBn}", cLeft, cursorY + 120f, metaPaint)
        if (order.address.isNotBlank()) {
            drawSingleLineEllipsized(canvas, "ঠিকানা: ${order.address}", cLeft, cursorY + 158f, 640f, metaPaint)
        }

        // Bold PAID / DUE Badge inside customer card
        val badgeColor = if (order.isPaid) emerald else rose
        val badgeBgColor = if (order.isPaid) emeraldSoft else roseBg
        val badgeTopText = if (order.isPaid) "PAID" else "DUE (বাকি)"
        val badgeSubText = if (order.isPaid) "পরিশোধিত" else BengaliFormatters.formatTaka(order.dueAmount)

        val badgeRect = RectF(WIDTH - PADDING - 260f, cursorY + 36f, WIDTH - PADDING - 24f, cursorY + 158f)
        fillPaint.color = badgeBgColor
        canvas.drawRoundRect(badgeRect, 18f, 18f, fillPaint)
        strokePaint.color = badgeColor
        strokePaint.strokeWidth = 3.5f
        canvas.drawRoundRect(badgeRect, 18f, 18f, strokePaint)

        val badgeMainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 30f
            color = badgeColor
            textAlign = Paint.Align.CENTER
        }
        val badgeSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 26f
            color = badgeColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeTopText, badgeRect.centerX(), badgeRect.top + 54f, badgeMainPaint)
        canvas.drawText(badgeSubText, badgeRect.centerX(), badgeRect.top + 96f, badgeSubPaint)

        // Itemized Table Header
        cursorY = customerBox.bottom + 30f
        val tableHeaderRect = RectF(PADDING.toFloat(), cursorY, (WIDTH - PADDING).toFloat(), cursorY + 64f)
        fillPaint.color = emerald
        canvas.drawRoundRect(tableHeaderRect, 14f, 14f, fillPaint)

        val thLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 25f
            color = Color.WHITE
        }
        val thCenter = TextPaint(thLeft).apply { textAlign = Paint.Align.CENTER }
        val thRight = TextPaint(thLeft).apply { textAlign = Paint.Align.RIGHT }

        val colNoX = PADDING + 36f
        val colNameX = PADDING + 82f
        val colQtyX = WIDTH - PADDING - 320f
        val colRateX = WIDTH - PADDING - 180f
        val colTotalX = WIDTH - PADDING - 24f

        val thTextY = cursorY + 42f
        canvas.drawText("নং", colNoX, thTextY, thCenter)
        canvas.drawText("পণ্যের বিবরণ", colNameX, thTextY, thLeft)
        canvas.drawText("সংখ্যা", colQtyX, thTextY, thCenter)
        canvas.drawText("দর", colRateX, thTextY, thRight)
        canvas.drawText("মোট", colTotalX, thTextY, thRight)

        cursorY = tableHeaderRect.bottom + 12f

        val tdLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 26f
            color = textPrimary
        }
        val tdCenter = TextPaint(tdLeft).apply { textAlign = Paint.Align.CENTER }
        val tdRight = TextPaint(tdLeft).apply { textAlign = Paint.Align.RIGHT }
        val tdRightBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 26f
            color = textPrimary
            textAlign = Paint.Align.RIGHT
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateBorder
            strokeWidth = 2f
        }

        order.items.forEachIndexed { idx, item ->
            val maxNameWidth = (colQtyX - colNameX - 42f).toInt().coerceAtLeast(240)
            val layout = StaticLayout.Builder
                .obtain(item.productName, 0, item.productName.length, tdLeft, maxNameWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()

            val rowHeight = maxOf(68f, layout.height + 28f)
            val baselineY = cursorY + 42f

            canvas.drawText(BengaliFormatters.formatIntBn(idx + 1), colNoX, baselineY, tdCenter)
            canvas.save()
            canvas.translate(colNameX, cursorY + 14f)
            layout.draw(canvas)
            canvas.restore()

            canvas.drawText(BengaliFormatters.formatIntBn(item.quantity), colQtyX, baselineY, tdCenter)
            canvas.drawText(BengaliFormatters.formatTaka(item.unitPrice), colRateX, baselineY, tdRight)
            canvas.drawText(BengaliFormatters.formatTaka(item.lineTotal), colTotalX, baselineY, tdRightBold)

            cursorY += rowHeight
            canvas.drawLine(PADDING.toFloat(), cursorY, (WIDTH - PADDING).toFloat(), cursorY, dividerPaint)
        }

        // Totals Summary Card (Right-aligned)
        cursorY += 28f
        val totalsLeft = WIDTH - PADDING - 460f
        val totalsRight = (WIDTH - PADDING).toFloat()
        val totalsRect = RectF(totalsLeft, cursorY, totalsRight, cursorY + 264f)
        fillPaint.color = slateBg
        canvas.drawRoundRect(totalsRect, 18f, 18f, fillPaint)
        strokePaint.color = slateBorder
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(totalsRect, 18f, 18f, strokePaint)

        var tY = cursorY + 44f
        val labelX = totalsLeft + 24f
        val valX = totalsRight - 24f

        fun drawSummaryRow(label: String, value: String, isBold: Boolean = false, valColor: Int = textPrimary) {
            val lPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = if (isBold) boldTypeface else baseTypeface
                textSize = if (isBold) 28f else 24f
                color = if (isBold) textPrimary else textMuted
            }
            val vPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                textSize = if (isBold) 30f else 25f
                color = valColor
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(label, labelX, tY, lPaint)
            canvas.drawText(value, valX, tY, vPaint)
            tY += if (isBold) 42f else 36f
        }

        drawSummaryRow("সাবটোটাল", BengaliFormatters.formatTaka(order.subtotal))
        drawSummaryRow("ডেলিভারি চার্জ", BengaliFormatters.formatTaka(order.deliveryCharge))
        if (order.discount > 0) {
            drawSummaryRow("ডিসকাউন্ট", "- ${BengaliFormatters.formatTaka(order.discount)}")
        }
        canvas.drawLine(labelX, tY - 22f, valX, tY - 22f, dividerPaint)
        tY += 8f
        drawSummaryRow("সর্বমোট বিল", BengaliFormatters.formatTaka(order.grandTotal), isBold = true, valColor = emeraldDeep)
        drawSummaryRow("অ্যাডভান্স / জমা", BengaliFormatters.formatTaka(order.paidAmount))
        drawSummaryRow(
            "মোট বাকি",
            BengaliFormatters.formatTaka(order.dueAmount),
            isBold = true,
            valColor = if (order.dueAmount > 0.01) rose else emerald
        )

        // Footer
        val finalContentBottom = maxOf(totalsRect.bottom + 44f, cursorY + 310f)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 22f
            color = textMuted
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(PADDING.toFloat(), finalContentBottom - 26f, (WIDTH - PADDING).toFloat(), finalContentBottom - 26f, dividerPaint)
        canvas.drawText(
            "আমাদের সাথে কেনাকাটার জন্য ধন্যবাদ! • স্মার্ট হিসাব",
            WIDTH / 2f,
            finalContentBottom + 12f,
            footerPaint
        )

        val croppedHeight = (finalContentBottom + 48f).toInt().coerceIn(600, bitmap.height)
        return Bitmap.createBitmap(bitmap, 0, 0, WIDTH, croppedHeight)
    }

    private fun drawSingleLineEllipsized(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint
    ) {
        val clipped = android.text.TextUtils.ellipsize(
            text,
            paint,
            maxWidth.coerceAtLeast(100f),
            android.text.TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(clipped, x, y, paint)
    }

    fun shareInvoiceImage(
        context: Context,
        order: Order,
        shop: ShopSettingsEntity
    ): Boolean {
        return runCatching {
            val bitmap = renderInvoiceBitmap(context, order, shop)
            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val file = File(dir, "SmartHisab_Invoice_${order.id}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, BengaliFormatters.buildOrderWhatsAppSummary(order, shop))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "ইনভয়েস ছবি শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun saveInvoiceToGallery(
        context: Context,
        order: Order,
        shop: ShopSettingsEntity
    ): Boolean {
        return runCatching {
            val bitmap = renderInvoiceBitmap(context, order, shop)
            val fileName = "SmartHisab_${order.id}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SmartHisab")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                // On Android 7-9 without requesting legacy storage permissions, launch Share Sheet
                shareInvoiceImage(context, order, shop)
            }
        }.getOrDefault(false)
    }

    fun shareBackupJsonFile(context: Context, jsonContent: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, "smart_hisab_backup.json")
            file.writeText(jsonContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "স্মার্ট হিসাব ব্যাকআপ ফাইল")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "JSON ব্যাকআপ শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
