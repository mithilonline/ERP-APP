package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.DeliveryNoteEntity
import com.example.data.local.DeliveryOption
import com.example.data.local.OrderWithDetails
import com.example.data.remote.ErpDeliveryNoteDto
import com.example.data.remote.ErpNextConfig
import java.io.File
import java.io.FileOutputStream

object PdfShareHelper {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points

    fun savePdfBytesToCache(context: Context, fileNameBase: String, pdfBytes: ByteArray): File {
        val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        val safeName = fileNameBase.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "document" }
        val file = File(dir, "$safeName.pdf")
        FileOutputStream(file).use { out ->
            out.write(pdfBytes)
            out.flush()
        }
        return file
    }

    fun generateSalesOrderPdf(context: Context, details: OrderWithDetails): File {
        val order = details.order
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#9A3412") }
        val accentPaint = Paint().apply { color = Color.parseColor("#D9480F") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF7ED")
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9480F")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rightPaint = Paint(bodyPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val rightBoldPaint = Paint(bodyBoldPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Top Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
        canvas.drawText("SALES ORDER", 36f, 42f, titlePaint)
        canvas.drawText(order.displayOrderCode, 36f, 64f, subtitlePaint)
        val companyLabel = ErpNextConfig.apiCompany ?: "OrderPulse ERPNext"
        val rightWhite = Paint(subtitlePaint).apply {
            textAlign = Paint.Align.RIGHT
            color = Color.WHITE
        }
        canvas.drawText(companyLabel, PAGE_WIDTH - 36f, 42f, rightWhite)
        canvas.drawText("Delivery Date: ${order.deliveryDate}", PAGE_WIDTH - 36f, 64f, rightWhite)

        var y = 124f
        canvas.drawText("CUSTOMER & SHIPPING", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText(order.customerName, 36f, y, bodyBoldPaint)
        y += 16f
        if (order.customerPhone.isNotBlank()) {
            canvas.drawText("Phone: ${order.customerPhone}", 36f, y, bodyPaint)
            y += 15f
        }
        if (order.formattedAddress.isNotBlank()) {
            for (line in wrapText(order.formattedAddress, 74)) {
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 14f
            }
        }
        val deliveryOpt = runCatching { DeliveryOption.valueOf(order.deliveryOption) }
            .getOrDefault(DeliveryOption.STANDARD_COURIER)
        canvas.drawText("Delivery Method: ${deliveryOpt.displayName}", 36f, y + 4f, bodyPaint)
        y += 18f
        if (!order.project.isNullOrBlank()) {
            canvas.drawText("Event / Project: ${order.project}", 36f, y, bodyBoldPaint)
            y += 16f
        }
        y += 10f

        // Table Header
        canvas.drawRect(36f, y - 14f, PAGE_WIDTH - 36f, y + 8f, Paint().apply { color = Color.parseColor("#F1F5F9") })
        canvas.drawText("ITEM", 42f, y, sectionPaint)
        canvas.drawText("QTY", 340f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("RATE", 445f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("AMOUNT", PAGE_WIDTH - 42f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
        y += 22f

        for (item in details.items) {
            if (y > PAGE_HEIGHT - 170f) break
            canvas.drawText(item.itemName.take(40), 42f, y, bodyBoldPaint)
            canvas.drawText("${item.quantity} ${item.uom}", 340f, y, rightPaint)
            canvas.drawText(Formatters.formatCurrency(item.rate, order.currency), 445f, y, rightPaint)
            canvas.drawText(Formatters.formatCurrency(item.amount, order.currency), PAGE_WIDTH - 42f, y, rightBoldPaint)
            y += 14f
            canvas.drawText(item.itemCode, 42f, y, Paint(bodyPaint).apply { textSize = 9f; color = Color.GRAY })
            y += 14f
            canvas.drawLine(36f, y - 6f, PAGE_WIDTH - 36f, y - 6f, dividerPaint)
            y += 6f
        }

        // Totals Block
        y += 10f
        canvas.drawText("Subtotal", 360f, y, bodyPaint)
        canvas.drawText(Formatters.formatCurrency(order.subtotal, order.currency), PAGE_WIDTH - 42f, y, rightPaint)
        y += 18f

        if (order.discountAmount > 0.0) {
            val discText = if (order.discountPercent > 0.0) {
                "Discount (${String.format(java.util.Locale.US, "%.1f", order.discountPercent)}%)"
            } else {
                "Discount"
            }
            canvas.drawText(discText, 360f, y, Paint(bodyPaint).apply { color = Color.parseColor("#0F766E") })
            canvas.drawText(
                "-${Formatters.formatCurrency(order.discountAmount, order.currency)}",
                PAGE_WIDTH - 42f,
                y,
                Paint(rightBoldPaint).apply { color = Color.parseColor("#0F766E") }
            )
            y += 18f
        }

        if (order.taxAmount > 0.0) {
            canvas.drawText("Tax (${order.taxRatePercent.toInt()}%)", 360f, y, bodyPaint)
            canvas.drawText(Formatters.formatCurrency(order.taxAmount, order.currency), PAGE_WIDTH - 42f, y, rightPaint)
            y += 18f
        }

        canvas.drawLine(350f, y - 6f, PAGE_WIDTH - 36f, y - 6f, accentPaint)
        y += 12f
        val grandLabelPaint = Paint(bodyBoldPaint).apply { textSize = 13f }
        val grandValPaint = Paint(rightBoldPaint).apply {
            textSize = 13f
            color = Color.parseColor("#0F766E")
        }
        canvas.drawText("Grand Total", 360f, y, grandLabelPaint)
        canvas.drawText(Formatters.formatCurrency(order.grandTotal, order.currency), PAGE_WIDTH - 42f, y, grandValPaint)
        y += 22f

        canvas.drawText("Paid", 360f, y, bodyPaint)
        canvas.drawText(Formatters.formatCurrency(order.paidAmount, order.currency), PAGE_WIDTH - 42f, y, rightPaint)
        y += 16f
        canvas.drawText("Balance Due", 360f, y, bodyBoldPaint)
        canvas.drawText(Formatters.formatCurrency(order.pendingAmount, order.currency), PAGE_WIDTH - 42f, y, rightBoldPaint)

        // Footer
        canvas.drawLine(36f, PAGE_HEIGHT - 54f, PAGE_WIDTH - 36f, PAGE_HEIGHT - 54f, dividerPaint)
        canvas.drawText(
            "Generated by OrderPulse · Frappe ERPNext Sales Order",
            36f,
            PAGE_HEIGHT - 34f,
            Paint(bodyPaint).apply { textSize = 9f; color = Color.GRAY }
        )

        document.finishPage(page)
        val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        val safeName = order.displayOrderCode.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, "SalesOrder_$safeName.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun generateDeliveryNotePdf(
        context: Context,
        note: DeliveryNoteEntity,
        orderDetails: OrderWithDetails? = null
    ): File {
        return generateDeliveryNotePdfInternal(
            context = context,
            dnName = note.erpDeliveryNoteName,
            customerName = orderDetails?.order?.customerName ?: "Customer",
            customerPhone = orderDetails?.order?.customerPhone.orEmpty(),
            shippingAddress = orderDetails?.order?.formattedAddress.orEmpty(),
            linkedOrderCode = orderDetails?.order?.displayOrderCode,
            postingDate = note.postingDate,
            status = note.status,
            transporterName = note.transporterName,
            trackingNumber = note.trackingNumber,
            totalQty = note.totalQty,
            grandTotal = note.grandTotal,
            currency = note.currency,
            orderDetails = orderDetails
        )
    }

    fun generateDeliveryNotePdfFromDto(
        context: Context,
        dto: ErpDeliveryNoteDto
    ): File {
        return generateDeliveryNotePdfInternal(
            context = context,
            dnName = dto.name,
            customerName = dto.customerName?.ifBlank { null } ?: dto.customer ?: "Customer",
            customerPhone = "",
            shippingAddress = "",
            linkedOrderCode = null,
            postingDate = dto.postingDate.orEmpty(),
            status = dto.status ?: "Submitted",
            transporterName = dto.transporterName.orEmpty(),
            trackingNumber = dto.lrNo.orEmpty(),
            totalQty = dto.totalQty ?: 0.0,
            grandTotal = dto.grandTotal ?: 0.0,
            currency = dto.currency?.takeIf { it.isNotBlank() } ?: "INR",
            orderDetails = null
        )
    }

    private fun generateDeliveryNotePdfInternal(
        context: Context,
        dnName: String,
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        linkedOrderCode: String?,
        postingDate: String,
        status: String,
        transporterName: String,
        trackingNumber: String,
        totalQty: Double,
        grandTotal: Double,
        currency: String,
        orderDetails: OrderWithDetails?
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0B2A22") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rightPaint = Paint(bodyPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val rightBoldPaint = Paint(bodyBoldPaint).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Top Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
        canvas.drawText("DELIVERY NOTE", 36f, 42f, titlePaint)
        canvas.drawText(dnName, 36f, 64f, subtitlePaint)
        val rightWhite = Paint(subtitlePaint).apply {
            textAlign = Paint.Align.RIGHT
            color = Color.WHITE
        }
        canvas.drawText("Status: $status", PAGE_WIDTH - 36f, 42f, rightWhite)
        if (postingDate.isNotBlank()) {
            canvas.drawText("Posted: $postingDate", PAGE_WIDTH - 36f, 64f, rightWhite)
        }

        var y = 124f
        canvas.drawText("DELIVER TO", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText(customerName, 36f, y, bodyBoldPaint)
        y += 16f
        if (customerPhone.isNotBlank()) {
            canvas.drawText("Phone: $customerPhone", 36f, y, bodyPaint)
            y += 15f
        }
        if (shippingAddress.isNotBlank()) {
            for (line in wrapText(shippingAddress, 74)) {
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 14f
            }
        }
        if (!linkedOrderCode.isNullOrBlank()) {
            canvas.drawText("Against Sales Order: $linkedOrderCode", 36f, y + 4f, bodyBoldPaint)
            y += 18f
        }
        if (transporterName.isNotBlank() || trackingNumber.isNotBlank()) {
            val carrierLine = listOfNotNull(
                transporterName.takeIf { it.isNotBlank() }?.let { "Transporter: $it" },
                trackingNumber.takeIf { it.isNotBlank() }?.let { "LR / Tracking: $it" }
            ).joinToString("   |   ")
            canvas.drawText(carrierLine, 36f, y + 4f, bodyPaint)
            y += 18f
        }
        y += 16f

        if (orderDetails != null && orderDetails.items.isNotEmpty()) {
            canvas.drawRect(36f, y - 14f, PAGE_WIDTH - 36f, y + 8f, Paint().apply { color = Color.parseColor("#F1F5F9") })
            canvas.drawText("DISPATCHED ITEMS", 42f, y, sectionPaint)
            canvas.drawText("QTY", 340f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
            canvas.drawText("RATE", 445f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
            canvas.drawText("AMOUNT", PAGE_WIDTH - 42f, y, Paint(sectionPaint).apply { textAlign = Paint.Align.RIGHT })
            y += 22f

            for (item in orderDetails.items) {
                if (y > PAGE_HEIGHT - 140f) break
                canvas.drawText(item.itemName.take(40), 42f, y, bodyBoldPaint)
                canvas.drawText("${item.quantity} ${item.uom}", 340f, y, rightPaint)
                canvas.drawText(Formatters.formatCurrency(item.rate, currency), 445f, y, rightPaint)
                canvas.drawText(Formatters.formatCurrency(item.amount, currency), PAGE_WIDTH - 42f, y, rightBoldPaint)
                y += 14f
                canvas.drawText(item.itemCode, 42f, y, Paint(bodyPaint).apply { textSize = 9f; color = Color.GRAY })
                y += 14f
                canvas.drawLine(36f, y - 6f, PAGE_WIDTH - 36f, y - 6f, dividerPaint)
                y += 6f
            }
        }

        y += 12f
        if (totalQty > 0.0) {
            val qtyStr = if (totalQty % 1.0 == 0.0) totalQty.toInt().toString() else totalQty.toString()
            canvas.drawText("Total Quantity Dispatched", 320f, y, bodyPaint)
            canvas.drawText(qtyStr, PAGE_WIDTH - 42f, y, rightBoldPaint)
            y += 18f
        }
        canvas.drawText("Delivery Note Total", 320f, y, Paint(bodyBoldPaint).apply { textSize = 13f })
        canvas.drawText(
            Formatters.formatCurrency(grandTotal, currency),
            PAGE_WIDTH - 42f,
            y,
            Paint(rightBoldPaint).apply { textSize = 13f; color = Color.parseColor("#0F766E") }
        )

        canvas.drawLine(36f, PAGE_HEIGHT - 54f, PAGE_WIDTH - 36f, PAGE_HEIGHT - 54f, dividerPaint)
        canvas.drawText(
            "Generated by OrderPulse · Frappe ERPNext Delivery Note",
            36f,
            PAGE_HEIGHT - 34f,
            Paint(bodyPaint).apply { textSize = 9f; color = Color.GRAY }
        )

        document.finishPage(page)
        val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        val safeName = dnName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, "DeliveryNote_$safeName.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    /**
     * Shares a PDF file via WhatsApp (preferring standard WhatsApp, then WhatsApp Business,
     * with a graceful system share sheet fallback if WhatsApp is not installed on the device).
     */
    fun sharePdfOnWhatsApp(
        context: Context,
        pdfFile: File,
        caption: String,
        customerPhone: String? = null
    ): Boolean {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, pdfFile.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val phoneDigits = Formatters.digitsOnly(customerPhone.orEmpty())
            if (phoneDigits.length >= 10) {
                putExtra("jid", "$phoneDigits@s.whatsapp.net")
            }
        }

        val whatsAppPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            isPackageInstalled(context, pkg)
        }

        return runCatching {
            if (whatsAppPackage != null) {
                val waIntent = Intent(baseIntent).apply {
                    setPackage(whatsAppPackage)
                }
                context.startActivity(waIntent)
            } else {
                val chooser = Intent.createChooser(baseIntent, "Share PDF on WhatsApp")
                context.startActivity(chooser)
            }
            true
        }.getOrElse {
            runCatching {
                val chooser = Intent.createChooser(baseIntent, "Share PDF")
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
