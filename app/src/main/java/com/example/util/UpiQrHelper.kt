package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.remote.ErpNextConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale

/**
 * Generates NPCI-compliant UPI payment deep links (`upi://pay?...`), crisp QR code bitmaps,
 * and shareable payment QR cards for receiving payments directly to the user's configured VPA.
 */
object UpiQrHelper {

    private val VPA_REGEX = Regex("^[a-zA-Z0-9._-]{2,256}@[a-zA-Z0-9]{2,64}$")

    fun normalizeVpa(raw: String): String = raw.trim().lowercase(Locale.US)

    fun isValidVpa(raw: String): Boolean {
        val cleaned = normalizeVpa(raw)
        return cleaned.isNotEmpty() && VPA_REGEX.matches(cleaned)
    }

    fun sanitizePayeeName(raw: String?): String {
        val fallback = ErpNextConfig.company.takeIf { it.isNotBlank() } ?: "OrderPulse"
        val cleaned = raw.orEmpty()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(50)
        return cleaned.ifBlank { fallback }
    }

    fun sanitizeNote(raw: String?): String {
        return raw.orEmpty()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(80)
    }

    /**
     * Builds a standards-compliant NPCI UPI payment URI (`upi://pay?...`).
     * Works with Google Pay, PhonePe, Paytm, BHIM, Amazon Pay, CRED, and all UPI apps.
     */
    fun buildUpiPaymentUri(
        vpa: String,
        payeeName: String,
        amount: Double? = null,
        note: String? = null,
        transactionRef: String? = null
    ): String {
        val cleanVpa = normalizeVpa(vpa)
        require(isValidVpa(cleanVpa)) { "Enter a valid UPI VPA (e.g. business@okaxis)." }

        val cleanPayee = sanitizePayeeName(payeeName)
        val params = mutableListOf(
            "pa=${urlEncode(cleanVpa)}",
            "pn=${urlEncode(cleanPayee)}",
            "cu=INR"
        )
        if (amount != null && amount > 0.0) {
            val formattedAmount = String.format(Locale.US, "%.2f", Formatters.roundMoney(amount))
            params.add("am=$formattedAmount")
        }
        val cleanNote = sanitizeNote(note)
        if (cleanNote.isNotBlank()) {
            params.add("tn=${urlEncode(cleanNote)}")
        }
        val cleanRef = transactionRef.orEmpty()
            .replace(Regex("[^A-Za-z0-9._-]"), "")
            .take(35)
        if (cleanRef.isNotBlank()) {
            params.add("tr=${urlEncode(cleanRef)}")
        }
        return "upi://pay?${params.joinToString("&")}"
    }

    /**
     * Generates a high-contrast black-on-white QR code [Bitmap] optimized for instant scanning
     * in bright event daylight and low-light indoor booths.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                pixels[rowOffset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    /**
     * Renders a branded Orange & White UPI payment card PNG containing the QR code, payee name,
     * VPA, amount, and optional order note, and opens WhatsApp or Android's share sheet.
     */
    fun shareUpiQrCard(
        context: Context,
        vpa: String,
        payeeName: String,
        amount: Double? = null,
        note: String? = null,
        transactionRef: String? = null,
        customerPhone: String? = null
    ): Boolean {
        return runCatching {
            val upiUri = buildUpiPaymentUri(
                vpa = vpa,
                payeeName = payeeName,
                amount = amount,
                note = note,
                transactionRef = transactionRef
            )
            val qrBitmap = generateQrBitmap(upiUri, sizePx = 680)
            val cardBitmap = renderShareableQrCardBitmap(
                qrBitmap = qrBitmap,
                vpa = normalizeVpa(vpa),
                payeeName = sanitizePayeeName(payeeName),
                amount = amount,
                note = sanitizeNote(note)
            )

            val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
            val safeRef = (transactionRef ?: "upi").replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(dir, "upi_qr_${safeRef}.png")
            FileOutputStream(file).use { out ->
                cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            qrBitmap.recycle()
            cardBitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val caption = buildString {
                append("Pay ${sanitizePayeeName(payeeName)} via UPI")
                if (amount != null && amount > 0.0) {
                    append("\nAmount: ${Formatters.formatCurrency(amount, "INR")}")
                }
                append("\nUPI ID: ${normalizeVpa(vpa)}")
                val cleanNote = sanitizeNote(note)
                if (cleanNote.isNotBlank()) {
                    append("\nRef: $cleanNote")
                }
                append("\nScan this QR code with GPay, PhonePe, Paytm, or any UPI app.")
            }

            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            val installedWhatsApp = whatsappPackages.firstOrNull { pkg ->
                isPackageInstalled(context, pkg)
            }

            if (installedWhatsApp != null) {
                val waIntent = Intent(baseIntent).apply {
                    setPackage(installedWhatsApp)
                    val digits = Formatters.digitsOnly(customerPhone.orEmpty())
                    if (digits.length >= 10) {
                        val jidNumber = if (digits.length == 10) "91$digits" else digits
                        putExtra("jid", "$jidNumber@s.whatsapp.net")
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val launched = runCatching {
                    context.startActivity(waIntent)
                    true
                }.getOrDefault(false)
                if (launched) return@runCatching true
            }

            val chooser = Intent.createChooser(baseIntent, "Share UPI Payment QR").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun renderShareableQrCardBitmap(
        qrBitmap: Bitmap,
        vpa: String,
        payeeName: String,
        amount: Double?,
        note: String
    ): Bitmap {
        val cardWidth = 960
        val cardHeight = 1280
        val output = Bitmap.createBitmap(cardWidth, cardHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Background
        canvas.drawColor(Color.parseColor("#F8FAFC"))

        // Outer white card
        val cardRect = RectF(40f, 40f, (cardWidth - 40).toFloat(), (cardHeight - 40).toFloat())
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, cardBorderPaint)

        // Orange header strip
        val headerRect = RectF(40f, 40f, (cardWidth - 40).toFloat(), 210f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9480F") }
        canvas.drawRoundRect(headerRect, 36f, 36f, headerPaint)
        canvas.drawRect(40f, 160f, (cardWidth - 40).toFloat(), 210f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF7ED")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(payeeName.take(32), cardWidth / 2f, 118f, titlePaint)
        canvas.drawText("SCAN & PAY WITH ANY UPI APP", cardWidth / 2f, 168f, subtitlePaint)

        // QR Code frame
        val qrLeft = (cardWidth - qrBitmap.width) / 2f
        val qrTop = 250f
        val qrFrame = RectF(qrLeft - 18f, qrTop - 18f, qrLeft + qrBitmap.width + 18f, qrTop + qrBitmap.height + 18f)
        canvas.drawRoundRect(qrFrame, 24f, 24f, cardBgPaint)
        canvas.drawRoundRect(qrFrame, 24f, 24f, cardBorderPaint)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        // Amount text
        val amountY = qrTop + qrBitmap.height + 86f
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val amountText = if (amount != null && amount > 0.0) {
            Formatters.formatCurrency(amount, "INR")
        } else {
            "Scan & Enter Amount"
        }
        canvas.drawText(amountText, cardWidth / 2f, amountY, amountPaint)

        // VPA pill
        val pillTop = amountY + 34f
        val pillRect = RectF(130f, pillTop, (cardWidth - 130).toFloat(), pillTop + 76f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF7ED") }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9480F")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(pillRect, 38f, 38f, pillBg)
        canvas.drawRoundRect(pillRect, 38f, 38f, pillBorder)

        val vpaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9A3412")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("UPI ID: $vpa", cardWidth / 2f, pillTop + 49f, vpaPaint)

        // Optional Note + Footer
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        if (note.isNotBlank()) {
            canvas.drawText(note.take(54), cardWidth / 2f, pillTop + 122f, notePaint)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("GPay  ·  PhonePe  ·  Paytm  ·  BHIM  ·  Any UPI App", cardWidth / 2f, cardHeight - 78f, footerPaint)

        return output
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            true
        }.getOrDefault(false)
    }
}
