package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.model.BusinessProfile
import com.example.data.model.InvoiceDocument
import com.example.data.model.Receipt
import java.io.File
import java.io.FileOutputStream

object PrintAndExportUtils {

    fun printHtmlDocument(context: Context, jobName: String, htmlBody: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    adapter,
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, htmlBody, "text/HTML", "UTF-8", null)
    }

    fun buildInvoiceHtml(
        profile: BusinessProfile,
        doc: InvoiceDocument,
        titleBn: String
    ): String {
        val rows = doc.items.joinToString("") { item ->
            """
            <tr>
              <td>${escapeHtml(item.productName)}</td>
              <td style="text-align:center;">${item.quantity}</td>
              <td style="text-align:right;">${formatTaka(item.unitPrice)}</td>
              <td style="text-align:right;">${formatTaka(item.lineTotal)}</td>
            </tr>
            """.trimIndent()
        }
        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8"/>
          <style>
            body { font-family: sans-serif; color: #102018; padding: 24px; }
            .header { border-bottom: 3px solid #087A3F; padding-bottom: 12px; margin-bottom: 16px; }
            .biz { font-size: 22px; font-weight: bold; color: #087A3F; }
            .badge { display: inline-block; background: #E8F7EF; color: #07552F; padding: 4px 10px; border-radius: 6px; font-weight: bold; font-size: 13px; }
            table { width: 100%; border-collapse: collapse; margin-top: 16px; }
            th { background: #087A3F; color: #fff; padding: 8px; text-align: left; }
            td { border-bottom: 1px solid #DCE5DF; padding: 8px; }
            .totals { margin-top: 16px; width: 260px; margin-left: auto; }
            .totals div { display: flex; justify-content: space-between; padding: 4px 0; }
            .grand { font-weight: bold; font-size: 17px; color: #087A3F; border-top: 2px solid #087A3F; padding-top: 6px; }
          </style>
        </head>
        <body>
          <div class="header">
            <div class="biz">${escapeHtml(profile.businessName)}</div>
            <div>${escapeHtml(profile.address)} | ${escapeHtml(profile.phone)}</div>
            <div style="margin-top:8px;"><span class="badge">$titleBn — ${escapeHtml(doc.invoiceNumber)}</span></div>
          </div>
          <div><b>Party:</b> ${escapeHtml(doc.partyName)}</div>
          <div><b>Date:</b> ${formatDateTime(doc.dateMillis, profile.language)}</div>
          <div><b>Payment:</b> ${escapeHtml(doc.paymentMethod)} (${doc.paymentStatus})</div>
          <table>
            <thead>
              <tr><th>Item</th><th style="text-align:center;">Qty</th><th style="text-align:right;">Price</th><th style="text-align:right;">Total</th></tr>
            </thead>
            <tbody>$rows</tbody>
          </table>
          <div class="totals">
            <div><span>Subtotal</span><span>${formatTaka(doc.subtotal)}</span></div>
            <div><span>Discount</span><span>${formatTaka(doc.discount)}</span></div>
            <div><span>Tax</span><span>${formatTaka(doc.tax)}</span></div>
            <div class="grand"><span>Grand Total</span><span>${formatTaka(doc.grandTotal)}</span></div>
            <div><span>Paid</span><span>${formatTaka(doc.paidAmount)}</span></div>
            <div><span>Due</span><span>${formatTaka(doc.dueAmount)}</span></div>
          </div>
          ${if (doc.notes.isNotBlank()) "<p><b>Notes:</b> ${escapeHtml(doc.notes)}</p>" else ""}
        </body>
        </html>
        """.trimIndent()
    }

    fun buildReceiptHtml(profile: BusinessProfile, receipt: Receipt): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8"/>
          <style>
            body { font-family: sans-serif; color: #102018; padding: 24px; }
            .box { border: 2px solid #087A3F; border-radius: 12px; padding: 20px; }
            .biz { font-size: 22px; font-weight: bold; color: #087A3F; }
            .amount { font-size: 26px; font-weight: bold; color: #087A3F; margin: 16px 0; }
          </style>
        </head>
        <body>
          <div class="box">
            <div class="biz">${escapeHtml(profile.businessName)}</div>
            <div>${escapeHtml(profile.phone)} | ${escapeHtml(profile.address)}</div>
            <hr/>
            <h3>Payment Receipt (${escapeHtml(receipt.receiptNumber)})</h3>
            <p><b>Customer:</b> ${escapeHtml(receipt.customerName)}</p>
            <p><b>Date:</b> ${formatDateTime(receipt.dateMillis, profile.language)}</p>
            <p><b>Method:</b> ${escapeHtml(receipt.paymentMethod)} | <b>Status:</b> ${receipt.paymentStatus}</p>
            <div class="amount">Received: ${formatTaka(receipt.amount)}</div>
            ${if (receipt.notes.isNotBlank()) "<p><b>Notes:</b> ${escapeHtml(receipt.notes)}</p>" else ""}
          </div>
        </body>
        </html>
    """.trimIndent()

    fun shareTextFile(context: Context, fileName: String, mimeType: String, content: String, chooserTitle: String) {
        val file = File(context.cacheDir, fileName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun saveBitmapToAppFiles(context: Context, bitmap: Bitmap, fileName: String): String {
        val dir = File(context.filesDir, "media")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
