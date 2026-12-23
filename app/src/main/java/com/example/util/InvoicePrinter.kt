package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.Order
import com.example.data.model.ShopSettingsEntity

/**
 * 1-Click Native Invoice Printer / Save-as-PDF utility.
 * Uses Android WebView + PrintManager to render clean A4/receipt HTML with native Bengali Unicode
 * rendering and embedded shop logo so zero Bengali font corruption occurs on PDF export.
 */
object InvoicePrinter {

    private var activeWebView: WebView? = null

    fun printOrSavePdf(
        context: Context,
        order: Order,
        shop: ShopSettingsEntity,
        onError: (String) -> Unit = {}
    ) {
        try {
            val webView = WebView(context)
            webView.settings.javaScriptEnabled = false
            webView.settings.allowFileAccess = false

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean = true

                override fun onPageFinished(view: WebView?, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager == null || view == null) {
                        onError("প্রিন্ট সার্ভিস চালু করা যায়নি")
                        return
                    }
                    val jobName = "SmartHisab_Invoice_${order.id}"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, adapter, attributes)
                    activeWebView = null
                }
            }

            activeWebView = webView
            val html = buildInvoiceHtml(order, shop)
            webView.loadDataWithBaseURL(null, html, "text/html; charset=utf-8", "UTF-8", null)
        } catch (e: Exception) {
            onError("ইনভয়েস প্রিন্ট করতে সমস্যা হয়েছে")
        }
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun buildInvoiceHtml(order: Order, shop: ShopSettingsEntity): String {
        val logoHtml = if (!shop.logoBase64.isNullOrBlank()) {
            """<img src="data:image/png;base64,${shop.logoBase64}" style="width:64px;height:64px;border-radius:12px;object-fit:cover;border:1px solid #d1fae5;" />"""
        } else {
            """<div style="width:56px;height:56px;border-radius:14px;background:#059669;color:#fff;font-size:26px;font-weight:700;display:flex;align-items:center;justify-content:center;">৳</div>"""
        }

        val itemRows = order.items.mapIndexed { index, item ->
            """
            <tr>
              <td style="padding:10px 8px;border-bottom:1px solid #e5e7eb;text-align:center;">${BengaliFormatters.formatIntBn(index + 1)}</td>
              <td style="padding:10px 8px;border-bottom:1px solid #e5e7eb;font-weight:500;">${escapeHtml(item.productName)}</td>
              <td style="padding:10px 8px;border-bottom:1px solid #e5e7eb;text-align:center;">${BengaliFormatters.formatIntBn(item.quantity)}</td>
              <td style="padding:10px 8px;border-bottom:1px solid #e5e7eb;text-align:right;">${BengaliFormatters.formatTaka(item.unitPrice)}</td>
              <td style="padding:10px 8px;border-bottom:1px solid #e5e7eb;text-align:right;font-weight:600;">${BengaliFormatters.formatTaka(item.lineTotal)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val badgeColor = if (order.isPaid) "#059669" else "#dc2626"
        val badgeBg = if (order.isPaid) "#ecfdf5" else "#fef2f2"
        val badgeText = if (order.isPaid) "PAID • পরিশোধিত" else "DUE • বাকি ${BengaliFormatters.formatTaka(order.dueAmount)}"

        return """
        <!DOCTYPE html>
        <html lang="bn">
        <head>
          <meta charset="UTF-8" />
          <style>
            @page { margin: 14mm; }
            body {
              font-family: 'Noto Sans Bengali', 'Hind Siliguri', sans-serif;
              color: #111827;
              margin: 0;
              padding: 20px;
              background: #ffffff;
            }
            .invoice-box {
              max-width: 720px;
              margin: 0 auto;
              border: 1px solid #e5e7eb;
              border-radius: 16px;
              overflow: hidden;
            }
            .header {
              background: #ecfdf5;
              padding: 24px;
              display: flex;
              justify-content: space-between;
              align-items: center;
              border-bottom: 2px solid #059669;
            }
            .brand { display: flex; gap: 14px; align-items: center; }
            .shop-name { font-size: 22px; font-weight: 700; color: #065f46; margin: 0; }
            .slogan { font-size: 13px; color: #047857; margin: 2px 0 4px 0; }
            .meta { font-size: 12px; color: #374151; line-height: 1.5; }
            .inv-tag { text-align: right; }
            .inv-title { font-size: 20px; font-weight: 700; color: #059669; margin: 0; }
            .inv-id { font-size: 14px; font-weight: 600; color: #111827; margin-top: 4px; }
            .section { padding: 20px 24px; }
            .customer-card {
              background: #f9fafb;
              border: 1px solid #e5e7eb;
              border-radius: 12px;
              padding: 14px 16px;
              display: flex;
              justify-content: space-between;
              align-items: flex-start;
              margin-bottom: 18px;
            }
            .badge {
              display: inline-block;
              padding: 6px 14px;
              border-radius: 999px;
              font-size: 13px;
              font-weight: 700;
              color: $badgeColor;
              background: $badgeBg;
              border: 1.5px solid $badgeColor;
            }
            table { width: 100%; border-collapse: collapse; font-size: 14px; }
            th {
              background: #059669;
              color: #ffffff;
              padding: 10px 8px;
              font-weight: 600;
            }
            .totals {
              margin-top: 18px;
              margin-left: auto;
              width: 280px;
              font-size: 14px;
            }
            .totals-row {
              display: flex;
              justify-content: space-between;
              padding: 5px 0;
              color: #374151;
            }
            .totals-grand {
              border-top: 2px solid #059669;
              margin-top: 6px;
              padding-top: 8px;
              font-size: 16px;
              font-weight: 700;
              color: #065f46;
            }
            .footer {
              text-align: center;
              padding: 16px;
              background: #f9fafb;
              border-top: 1px solid #e5e7eb;
              font-size: 12px;
              color: #6b7280;
            }
          </style>
        </head>
        <body>
          <div class="invoice-box">
            <div class="header">
              <div class="brand">
                $logoHtml
                <div>
                  <h1 class="shop-name">${escapeHtml(shop.shopName)}</h1>
                  <div class="slogan">${escapeHtml(shop.slogan)}</div>
                  <div class="meta">📞 ${escapeHtml(shop.phone)} • 📍 ${escapeHtml(shop.address)}</div>
                </div>
              </div>
              <div class="inv-tag">
                <div class="inv-title">ইনভয়েস</div>
                <div class="inv-id">#${escapeHtml(order.id)}</div>
                <div class="meta">তারিখ: ${BengaliFormatters.formatDateBn(order.createdAtMillis)}</div>
              </div>
            </div>
            <div class="section">
              <div class="customer-card">
                <div>
                  <div style="font-size:12px;color:#6b7280;margin-bottom:4px;">কাস্টমারের বিবরণ</div>
                  <div style="font-size:16px;font-weight:700;">${escapeHtml(order.customerName)}</div>
                  <div class="meta">📞 ${escapeHtml(order.phone)}</div>
                  <div class="meta">📍 ${escapeHtml(order.address)}</div>
                  <div class="meta">মাধ্যম: ${escapeHtml(order.source.labelBn)} • পেমেন্ট: ${escapeHtml(order.paymentMethod.labelBn)}</div>
                </div>
                <div>
                  <span class="badge">$badgeText</span>
                </div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th style="width:40px;text-align:center;">নং</th>
                    <th style="text-align:left;">পণ্যের নাম</th>
                    <th style="width:65px;text-align:center;">পরিমাণ</th>
                    <th style="width:95px;text-align:right;">দর</th>
                    <th style="width:105px;text-align:right;">মোট</th>
                  </tr>
                </thead>
                <tbody>
                  $itemRows
                </tbody>
              </table>
              <div class="totals">
                <div class="totals-row"><span>সাবটোটাল</span><span>${BengaliFormatters.formatTaka(order.subtotal)}</span></div>
                <div class="totals-row"><span>ডেলিভারি চার্জ</span><span>${BengaliFormatters.formatTaka(order.deliveryCharge)}</span></div>
                <div class="totals-row"><span>ডিসকাউন্ট</span><span>-${BengaliFormatters.formatTaka(order.discount)}</span></div>
                <div class="totals-row totals-grand"><span>সর্বমোট বিল</span><span>${BengaliFormatters.formatTaka(order.grandTotal)}</span></div>
                <div class="totals-row"><span>অ্যাডভান্স / জমা</span><span>${BengaliFormatters.formatTaka(order.paidAmount)}</span></div>
                <div class="totals-row" style="font-weight:700;color:$badgeColor;"><span>বাকি পরিমাণ</span><span>${BengaliFormatters.formatTaka(order.dueAmount)}</span></div>
              </div>
            </div>
            <div class="footer">
              আমাদের সাথে কেনাকাটার জন্য আন্তরিক ধন্যবাদ! • স্মার্ট হিসাব দ্বারা প্রস্তুতকৃত ইনভয়েস
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }
}
