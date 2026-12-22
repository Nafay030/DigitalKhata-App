package com.example.util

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
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BusinessEntity
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val currencySymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
    }

    fun formatRs(amount: Double, showZeroDecimals: Boolean = false): String {
        val absVal = abs(amount)
        val formatted = if (!showZeroDecimals && absVal % 1.0 == 0.0) {
            DecimalFormat("#,##0", currencySymbols).format(absVal)
        } else {
            DecimalFormat("#,##0.##", currencySymbols).format(absVal)
        }
        return if (amount < 0) "-Rs $formatted" else "Rs $formatted"
    }

    fun formatAmount(amount: Double): String {
        val absVal = abs(amount)
        return if (absVal % 1.0 == 0.0) {
            DecimalFormat("#,##0", currencySymbols).format(absVal)
        } else {
            DecimalFormat("#,##0.##", currencySymbols).format(absVal)
        }
    }

    fun formatCompactRs(amount: Double): String {
        return when {
            abs(amount) >= 1_000_000 -> "Rs ${DecimalFormat("0.#").format(amount / 1_000_000)}M"
            abs(amount) >= 1_000 -> "Rs ${DecimalFormat("0.#").format(amount / 1_000)}k"
            else -> formatRs(amount)
        }
    }

    fun formatQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            DecimalFormat("#,##0", currencySymbols).format(qty)
        } else {
            DecimalFormat("#,##0.##", currencySymbols).format(qty)
        }
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("EEE, dd MMM yy · hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatRelativeDateTime(millis: Long): String {
        val calNow = Calendar.getInstance()
        val calThen = Calendar.getInstance().apply { timeInMillis = millis }
        val sameDay = calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calThen.get(Calendar.DAY_OF_YEAR)
        return if (sameDay) {
            "Today · ${SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))}"
        } else {
            SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(Date(millis))
        }
    }

    fun formatDateOnly(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))

    fun formatDayHeader(millis: Long): String =
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date(millis)).uppercase(Locale.US)

    fun formatTimeOnly(millis: Long): String =
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))

    fun formatMonthName(millis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("MMMM", Locale.US).format(Date(millis))

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isSameMonth(millis: Long, referenceMillis: Long = System.currentTimeMillis()): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = millis }
        val c2 = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.MONTH) == c2.get(Calendar.MONTH)
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.US)
        }
    }
}

object ShareAndPdfHelper {
    private fun sharedDir(context: Context): File {
        val dir = File(context.cacheDir, "shared")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareTablePdf(
        context: Context,
        fileName: String,
        businessName: String,
        reportTitle: String,
        summaryLine: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val brandPaint = Paint().apply {
            color = Color.parseColor("#E64A19")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE4D6")
            textSize = 11f
        }
        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1D21")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#FFF0E8") }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C83E1D")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2D34")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E6E8EC")
            strokeWidth = 1f
        }

        fun drawHeader(pCanvas: Canvas) {
            pCanvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, brandPaint)
            pCanvas.drawText(businessName.ifBlank { "Digital Khata" }, 32f, 34f, titlePaint)
            pCanvas.drawText(
                "$reportTitle  ·  Generated ${Formatters.formatDateTime(System.currentTimeMillis())}",
                32f,
                56f,
                subtitlePaint
            )
        }

        drawHeader(canvas)
        var y = 104f
        canvas.drawText(summaryLine, 32f, y, summaryPaint)
        y += 18f

        val colCount = headers.size.coerceAtLeast(1)
        val tableWidth = pageWidth - 64f
        val colWidth = tableWidth / colCount

        fun drawTableHeader() {
            canvas.drawRect(32f, y, pageWidth - 32f, y + 24f, headerBgPaint)
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(22), 38f + idx * colWidth, y + 16f, headerTextPaint)
            }
            y += 28f
        }

        drawTableHeader()

        if (rows.isEmpty()) {
            canvas.drawText("No records available for this report.", 38f, y + 16f, cellPaint)
        } else {
            rows.forEach { row ->
                if (y > pageHeight - 56f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    drawHeader(canvas)
                    y = 98f
                    drawTableHeader()
                }
                row.forEachIndexed { idx, cell ->
                    canvas.drawText(cell.take(24), 38f + idx * colWidth, y + 12f, cellPaint)
                }
                canvas.drawLine(32f, y + 18f, pageWidth - 32f, y + 18f, linePaint)
                y += 22f
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8E94A0")
            textSize = 8.5f
        }
        canvas.drawText("Digital Khata · Offline Accounting Report · Page $pageNum", 32f, pageHeight - 24f, footerPaint)
        pdf.finishPage(page)

        val file = File(sharedDir(context), "$fileName.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", reportTitle)
    }

    fun shareInvoicePdf(
        context: Context,
        business: BusinessEntity,
        bill: BillEntity,
        items: List<BillItemEntity>
    ) {
        val accentHex = when (bill.colorIndex) {
            1 -> "#64748B"
            2 -> "#0D7C7B"
            3 -> "#1E293B"
            else -> "#E64A19"
        }
        val accent = Color.parseColor(accentHex)

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val accentPaint = Paint().apply { color = accent }
        val bigTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1D21")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        // Accent top bar
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 10f, accentPaint)
        canvas.drawText("INVOICE", 40f, 70f, bigTitle)
        canvas.drawText(business.name.ifBlank { "Digital Khata" }, 40f, 96f, boldPaint)
        if (business.phone.isNotBlank()) canvas.drawText(business.phone, 40f, 112f, bodyPaint)
        if (business.address.isNotBlank()) canvas.drawText(business.address, 40f, 128f, bodyPaint)

        canvas.drawText("Invoice No: #${bill.billNumber}", 380f, 64f, boldPaint)
        canvas.drawText("Date: ${Formatters.formatDateOnly(bill.timestamp)}", 380f, 82f, bodyPaint)
        canvas.drawText("Status: ${bill.paymentMode.replace("_", " ")}", 380f, 100f, bodyPaint)

        canvas.drawText("BILL TO:", 40f, 166f, boldPaint)
        canvas.drawText(bill.customerName.ifBlank { "Walk-in Customer" }, 40f, 184f, bodyPaint)

        var y = 216f
        canvas.drawRect(40f, y, pageWidth - 40f, y + 26f, accentPaint)
        canvas.drawText("ITEM", 52f, y + 17f, whiteBold)
        canvas.drawText("QTY", 330f, y + 17f, whiteBold)
        canvas.drawText("RATE", 395f, y + 17f, whiteBold)
        canvas.drawText("TOTAL", 480f, y + 17f, whiteBold)
        y += 30f

        items.forEach { item ->
            canvas.drawText(item.description.take(36), 52f, y + 14f, bodyPaint)
            canvas.drawText(Formatters.formatQty(item.quantity), 330f, y + 14f, bodyPaint)
            canvas.drawText(Formatters.formatAmount(item.unitPrice), 395f, y + 14f, bodyPaint)
            canvas.drawText(Formatters.formatAmount(item.total), 480f, y + 14f, boldPaint)
            canvas.drawLine(40f, y + 22f, pageWidth - 40f, y + 22f, linePaint)
            y += 28f
        }

        y += 20f
        canvas.drawText("Sub-total:", 380f, y, bodyPaint)
        canvas.drawText(Formatters.formatRs(bill.subtotal), 470f, y, bodyPaint)
        y += 18f
        canvas.drawText("Tax (${Formatters.formatQty(bill.taxPercent)}%):", 380f, y, bodyPaint)
        canvas.drawText(Formatters.formatRs(bill.subtotal * bill.taxPercent / 100.0), 470f, y, bodyPaint)
        y += 18f
        canvas.drawText("Discount (${Formatters.formatQty(bill.discountPercent)}%):", 380f, y, bodyPaint)
        canvas.drawText("-${Formatters.formatRs(bill.subtotal * bill.discountPercent / 100.0)}", 470f, y, bodyPaint)
        y += 24f
        canvas.drawLine(375f, y - 14f, pageWidth - 40f, y - 14f, accentPaint)
        val totalPaint = Paint(boldPaint).apply {
            textSize = 13f
            color = accent
        }
        canvas.drawText("Grand Total:", 380f, y + 4f, totalPaint)
        canvas.drawText(Formatters.formatRs(bill.grandTotal), 470f, y + 4f, totalPaint)

        if (bill.notes.isNotBlank()) {
            y += 50f
            canvas.drawText("Notes:", 40f, y, boldPaint)
            canvas.drawText(bill.notes.take(80), 40f, y + 16f, bodyPaint)
        }
        if (bill.terms.isNotBlank()) {
            y += 42f
            canvas.drawText("Terms & Conditions:", 40f, y, boldPaint)
            canvas.drawText(bill.terms.take(80), 40f, y + 16f, bodyPaint)
        }

        canvas.drawText("Digital Khata Invoice", 40f, pageHeight - 28f, bodyPaint)
        pdf.finishPage(page)

        val file = File(sharedDir(context), "invoice_${bill.billNumber}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", "Share Invoice #${bill.billNumber}")
    }

    fun shareBusinessCardImage(context: Context, business: BusinessEntity) {
        val width = 1080
        val height = 620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val resId = when (business.cardTemplate) {
            1 -> R.drawable.img_card_gold_wave
            2 -> R.drawable.img_card_navy_geo
            else -> R.drawable.img_card_mandala
        }
        val bg = BitmapFactory.decodeResource(context.resources, resId)
        val destRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(bg, Rect(0, 0, bg.width, bg.height), destRect, Paint(Paint.FILTER_BITMAP_FLAG))

        val isDark = business.cardTemplate == 2
        val primaryColor = when (business.cardTemplate) {
            1 -> Color.parseColor("#8C5A16")
            2 -> Color.parseColor("#F5D08A")
            else -> Color.parseColor("#C83E1D")
        }
        val textColor = if (isDark) Color.WHITE else Color.parseColor("#1F2937")
        val subColor = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#64748B")

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        val ownerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = 24f
        }
        val rightInfoPaint = Paint(infoPaint).apply {
            textAlign = Paint.Align.RIGHT
        }

        val centerY = if (business.cardTemplate == 0) 355f else 285f
        canvas.drawText(business.name, width / 2f, centerY, namePaint)
        canvas.drawText(business.category.ifBlank { "Business" }, width / 2f, centerY + 42f, catPaint)

        canvas.drawText(business.ownerName.ifBlank { "Owner" }, 64f, height - 102f, ownerPaint)
        canvas.drawText(business.phone.ifBlank { "Add phone number" }, 64f, height - 62f, infoPaint)
        canvas.drawText(business.address.ifBlank { "" }, width - 64f, height - 62f, rightInfoPaint)

        val file = File(sharedDir(context), "business_card_${business.id}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        shareFile(context, file, "image/png", "Share Business Card")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
