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
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessCardTextCodec
import com.example.data.BusinessEntity
import com.example.data.displayCode
import java.io.ByteArrayOutputStream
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

    fun formatBillEntryDate(millis: Long): String {
        val entryCal = Calendar.getInstance().apply { timeInMillis = millis }
        val nowCal = Calendar.getInstance()
        val pattern = if (entryCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)) "dd MMM" else "dd MMM yy"
        return SimpleDateFormat(pattern, Locale.US).format(Date(millis))
    }

    private val BILL_DATE_PREFIX_REGEX =
        Regex("^(\\d{2} [A-Za-z]{3}(?: \\d{2,4})?)\\s*·\\s*(.+)$", RegexOption.DOT_MATCHES_ALL)

    /** Splits "24 Dec · Sugar" into ("24 Dec" to "Sugar"), or (null to description) when untagged. */
    fun splitBillItemDate(description: String): Pair<String?, String> {
        val match = BILL_DATE_PREFIX_REGEX.matchEntire(description.trim())
        return if (match != null) match.groupValues[1] to match.groupValues[2].trim()
        else null to description
    }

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
            color = Color.parseColor("#1E7E58")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F0E6")
            textSize = 11f
        }
        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1D21")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#EAF6F1") }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#166143")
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
            else -> "#1E7E58"
        }
        val accent = Color.parseColor(accentHex)

        val isTotalBill = bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST
        val isPurchaseBill = bill.paymentMode == BillPaymentMode.PURCHASE
        val alreadyPaid = if (bill.taxPercent == 0.0 && bill.discountPercent == 0.0) {
            (bill.subtotal - bill.grandTotal).takeIf { it > 0.01 } ?: 0.0
        } else 0.0
        val parsedItems = items.map { Formatters.splitBillItemDate(it.description) }
        val itemRowHeights = parsedItems.map { (dateTag, _) -> if (dateTag != null) 38f else 28f }
        val rowsTotalHeight = if (items.isEmpty()) 34f else itemRowHeights.sum()
        val summaryLines = 1 +
            (if (bill.taxPercent > 0.0) 1 else 0) +
            (if (bill.discountPercent > 0.0) 1 else 0) +
            (if (alreadyPaid > 0.0) 1 else 0)
        val notesHeight = if (bill.notes.isNotBlank()) 44f else 0f
        val computedHeight = (194f + 30f + rowsTotalHeight + 20f + summaryLines * 18f + 34f + notesHeight + 56f).toInt()

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = maxOf(380, computedHeight)
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val accentPaint = Paint().apply { color = accent }
        val bigTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 32f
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
        val dateSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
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
        val heading = when {
            isTotalBill -> "TOTAL BILL"
            isPurchaseBill -> "PURCHASE BILL"
            else -> "INVOICE"
        }
        canvas.drawText(heading, 40f, 66f, bigTitle)
        canvas.drawText(business.name.ifBlank { "Digital Khata" }, 40f, 92f, boldPaint)
        if (business.phone.isNotBlank()) canvas.drawText(business.phone, 40f, 108f, bodyPaint)
        if (business.address.isNotBlank()) canvas.drawText(business.address, 40f, 124f, bodyPaint)

        canvas.drawText(bill.displayCode(), 380f, 60f, boldPaint)
        canvas.drawText("Date: ${Formatters.formatDateOnly(bill.timestamp)}", 380f, 78f, bodyPaint)
        canvas.drawText(
            "Status: ${if (isTotalBill) "PAYMENT DUE" else bill.paymentMode.replace("_", " ")}",
            380f,
            96f,
            bodyPaint
        )

        val pdfBillToLabel = if (isPurchaseBill) "PURCHASE FROM:" else "BILL TO:"
        val pdfPartyName = bill.customerName.ifBlank { if (isPurchaseBill) "Supplier" else "Walk-in Customer" }
        canvas.drawText(pdfBillToLabel, 40f, 166f, boldPaint)
        val pdfLabelW = boldPaint.measureText(pdfBillToLabel)
        canvas.drawText(pdfPartyName, 40f + pdfLabelW + 8f, 166f, bodyPaint)

        var y = 194f
        canvas.drawRect(40f, y, pageWidth - 40f, y + 26f, accentPaint)
        canvas.drawText("ITEM", 52f, y + 17f, whiteBold)
        canvas.drawText("QTY", 330f, y + 17f, whiteBold)
        canvas.drawText("RATE", 395f, y + 17f, whiteBold)
        canvas.drawText("TOTAL", 480f, y + 17f, whiteBold)
        y += 30f

        if (items.isEmpty()) {
            canvas.drawText("No items added", 52f, y + 16f, dateSubPaint)
            y += 34f
        } else {
            items.forEachIndexed { idx, item ->
                val (dateTag, baseDesc) = parsedItems[idx]
                val rowH = itemRowHeights[idx]
                canvas.drawText(baseDesc.take(40), 52f, y + 14f, bodyPaint)
                if (dateTag != null) {
                    canvas.drawText(dateTag, 52f, y + 26f, dateSubPaint)
                }
                canvas.drawText(Formatters.formatQty(item.quantity), 330f, y + 14f, bodyPaint)
                canvas.drawText(Formatters.formatAmount(item.unitPrice), 395f, y + 14f, bodyPaint)
                canvas.drawText(Formatters.formatAmount(item.total), 480f, y + 14f, boldPaint)
                canvas.drawLine(40f, y + rowH - 6f, pageWidth - 40f, y + rowH - 6f, linePaint)
                y += rowH
            }
        }

        y += 18f
        canvas.drawText("Sub-total:", 380f, y, bodyPaint)
        canvas.drawText(Formatters.formatRs(bill.subtotal), 470f, y, bodyPaint)
        if (bill.taxPercent > 0.0) {
            y += 18f
            canvas.drawText("Tax (${Formatters.formatQty(bill.taxPercent)}%):", 380f, y, bodyPaint)
            canvas.drawText(Formatters.formatRs(bill.subtotal * bill.taxPercent / 100.0), 470f, y, bodyPaint)
        }
        if (bill.discountPercent > 0.0) {
            y += 18f
            canvas.drawText("Discount (${Formatters.formatQty(bill.discountPercent)}%):", 380f, y, bodyPaint)
            canvas.drawText("-${Formatters.formatRs(bill.subtotal * bill.discountPercent / 100.0)}", 470f, y, bodyPaint)
        }
        if (alreadyPaid > 0.0) {
            y += 18f
            canvas.drawText("Already Paid:", 380f, y, bodyPaint)
            canvas.drawText("-${Formatters.formatRs(alreadyPaid)}", 470f, y, bodyPaint)
        }
        y += 24f
        canvas.drawLine(375f, y - 14f, pageWidth - 40f, y - 14f, accentPaint)
        val totalPaint = Paint(boldPaint).apply {
            textSize = 13f
            color = accent
        }
        canvas.drawText(if (isTotalBill) "Balance Due:" else "Grand Total:", 380f, y + 4f, totalPaint)
        canvas.drawText(Formatters.formatRs(bill.grandTotal), 470f, y + 4f, totalPaint)

        if (bill.notes.isNotBlank()) {
            y += 32f
            canvas.drawText("Notes:", 40f, y, boldPaint)
            canvas.drawText(bill.notes.take(86), 40f, y + 15f, bodyPaint)
        }

        canvas.drawText("Digital Khata", 40f, pageHeight - 24f, dateSubPaint)
        pdf.finishPage(page)

        val prefix = if (isTotalBill) "total" else "invoice"
        val file = File(sharedDir(context), "${prefix}_${bill.billNumber}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", "Share ${bill.displayCode()}")
    }

    private fun invoiceAccentColor(colorIndex: Int): Int {
        val accentHex = when (colorIndex) {
            1 -> "#64748B"
            2 -> "#0D7C7B"
            3 -> "#1E293B"
            else -> "#1E7E58"
        }
        return Color.parseColor(accentHex)
    }

    fun renderInvoiceBitmap(
        business: BusinessEntity,
        bill: BillEntity,
        items: List<BillItemEntity>,
        isPaid: Boolean = false,
        isSupplierParty: Boolean = false
    ): Bitmap {
        val width = 1080
        val padX = 72f
        val contentWidth = width - padX * 2f
        val ink = Color.parseColor("#111827")
        val inkSecondary = Color.parseColor("#475569")
        val muted = Color.parseColor("#64748B")
        val ruleColor = Color.parseColor("#E2E8F0")
        val headerBgColor = Color.parseColor("#F1F5F9")

        val inkRulePaint = Paint().apply {
            color = ink
            strokeWidth = 3f
        }
        val linePaint = Paint().apply {
            color = ruleColor
            strokeWidth = 2f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerBgColor }
        val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ruleColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 62f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bizPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 24f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 22f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 21f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightBold = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightSub = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightMuted = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerRight = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }
        val itemDescPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 26f
        }
        val itemValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 25f
            textAlign = Paint.Align.RIGHT
        }
        val itemTotalPaint = Paint(itemValPaint).apply {
            color = ink
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 21f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalRight = Paint(totalPaint).apply { textAlign = Paint.Align.RIGHT }
        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 23f
        }

        val descColWidth = (contentWidth * 0.46f).toInt()
        val parsedItems = items.map { Formatters.splitBillItemDate(it.description) }
        val itemLayouts = parsedItems.map { (_, baseDesc) ->
            StaticLayout.Builder.obtain(
                baseDesc, 0, baseDesc.length, itemDescPaint, descColWidth
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()
        }
        val dateTagHeight = 28f
        val notesLayout = if (bill.notes.isNotBlank()) {
            StaticLayout.Builder.obtain(
                bill.notes, 0, bill.notes.length, noteTextPaint, (contentWidth * 0.72f).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()
        } else null

        val isPurchaseBill = bill.paymentMode == BillPaymentMode.PURCHASE
        val isTotalBill = bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST
        val isSupplierBill = isPurchaseBill || (isTotalBill && isSupplierParty)
        val hasPaymentBox = !isSupplierBill &&
            (bill.paymentBankName.isNotBlank() || bill.paymentAccountNumber.isNotBlank())
        val rightPaymentLinesCount = (if (bill.paymentAccountTitle.isNotBlank()) 1 else 0) +
            (if (bill.paymentAccountNumber.isNotBlank()) 1 else 0)
        val paymentLinesCount = maxOf(
            if (bill.paymentBankName.isNotBlank()) 1 else 0,
            rightPaymentLinesCount
        )
        val paymentBoxHeight = if (hasPaymentBox) (44f + paymentLinesCount * 32f + 16f + 24f) else 0f

        val headerHeight = 250f +
            (if (business.phone.isNotBlank()) 34f else 0f) +
            (if (business.address.isNotBlank()) 34f else 0f)
        val rowsHeight = if (items.isEmpty()) 80f else itemLayouts.indices.sumOf { idx ->
            val extraDate = if (parsedItems[idx].first != null) dateTagHeight else 0f
            (itemLayouts[idx].height + extraDate + 44f).toDouble()
        }.toFloat()
        val notesBlockHeight = if (notesLayout != null) (notesLayout.height + 64f) else 0f
        val alreadyPaidEstimate = if (bill.taxPercent == 0.0 && bill.discountPercent == 0.0) {
            (bill.subtotal - bill.grandTotal).takeIf { it > 0.01 } ?: 0.0
        } else 0.0
        val summaryRowsExtra = (if (bill.taxPercent > 0.0) 40f else 0f) +
            (if (bill.discountPercent > 0.0) 40f else 0f) +
            (if (alreadyPaidEstimate > 0.0) 40f else 0f)
        val totalsBlockHeight = 110f + summaryRowsExtra
        // Auto-adjust height snugly to actual content (compact bills stay compact, long bills expand fully)
        val height = (22f + headerHeight + 18f + 44f + 42f + 64f + rowsHeight + 48f +
            notesBlockHeight + paymentBoxHeight + totalsBlockHeight + 104f).toInt()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        var y = 126f
        val docHeading = when {
            isTotalBill && isSupplierBill -> "TOTAL PURCHASE"
            isTotalBill -> "TOTAL BILL"
            isPurchaseBill -> "PURCHASE BILL"
            else -> "INVOICE"
        }
        canvas.drawText(docHeading, padX, y, titlePaint)
        canvas.drawText(bill.displayCode(), width - padX, y - 24f, rightBold)
        canvas.drawText(Formatters.formatDateOnly(bill.timestamp), width - padX, y + 12f, rightSub)
        canvas.drawText(Formatters.formatTimeOnly(bill.timestamp), width - padX, y + 42f, rightMuted)

        val showPaidBadge = isPaid && bill.paymentMode != BillPaymentMode.CASH_IN
        val statusLabel = when {
            showPaidBadge -> "PAID"
            bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST -> "PAYMENT DUE"
            else -> bill.paymentMode.replace("_", " ")
        }
        val badgeWidth = badgeTextPaint.measureText(statusLabel) + 40f
        val badgeRect = RectF(width - padX - badgeWidth, y + 60f, width - padX, y + 102f)
        if (showPaidBadge) {
            val paidBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6F7F0") }
            val paidBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0EA96B")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val paidTextPaint = Paint(badgeTextPaint).apply { color = Color.parseColor("#067647") }
            canvas.drawRoundRect(badgeRect, 12f, 12f, paidBgPaint)
            canvas.drawRoundRect(badgeRect, 12f, 12f, paidBorderPaint)
            canvas.drawText(statusLabel, badgeRect.centerX(), badgeRect.centerY() + 7f, paidTextPaint)
        } else {
            canvas.drawRoundRect(badgeRect, 12f, 12f, headerBgPaint)
            canvas.drawRoundRect(badgeRect, 12f, 12f, badgeBorderPaint)
            canvas.drawText(statusLabel, badgeRect.centerX(), badgeRect.centerY() + 7f, badgeTextPaint)
        }

        y += 54f
        canvas.drawText(business.name.ifBlank { "My Business" }, padX, y, bizPaint)
        if (business.phone.isNotBlank()) {
            y += 34f
            canvas.drawText(business.phone, padX, y, subPaint)
        }
        if (business.address.isNotBlank()) {
            y += 34f
            canvas.drawText(business.address.take(46), padX, y, subPaint)
        }

        y = maxOf(y + 56f, 22f + headerHeight + 18f)
        canvas.drawLine(padX, y, width - padX, y, inkRulePaint)
        y += 44f

        val billToLabel = if (isSupplierBill) "PURCHASE FROM:" else "BILL TO:"
        val partyDisplayName = bill.customerName.ifBlank { if (isSupplierBill) "Supplier" else "Walk-in Customer" }
        canvas.drawText(billToLabel, padX, y, labelPaint)
        val labelWidth = labelPaint.measureText(billToLabel)
        canvas.drawText(partyDisplayName, padX + labelWidth + 14f, y, bizPaint)
        y += 42f

        // Clean light-gray table header
        val tableHeaderHeight = 64f
        val tableHeaderRect = RectF(padX, y, width - padX, y + tableHeaderHeight)
        canvas.drawRoundRect(tableHeaderRect, 10f, 10f, headerBgPaint)
        val colQtyX = padX + contentWidth * 0.60f
        val colRateX = padX + contentWidth * 0.79f
        val colTotalX = width - padX - 20f
        val headerBaseY = y + 40f
        canvas.drawText("ITEM", padX + 20f, headerBaseY, headerTextPaint)
        canvas.drawText("QTY", colQtyX, headerBaseY, headerRight)
        canvas.drawText("RATE", colRateX, headerBaseY, headerRight)
        canvas.drawText("TOTAL", colTotalX, headerBaseY, headerRight)
        y += tableHeaderHeight

        if (items.isEmpty()) {
            canvas.drawText("No items added", padX + 20f, y + 50f, mutedPaint)
            y += 80f
        } else {
            val itemDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 20f
            }
            items.forEachIndexed { idx, item ->
                val layout = itemLayouts[idx]
                val (dateTag, _) = parsedItems[idx]
                val rowTop = y + 22f
                canvas.save()
                canvas.translate(padX + 20f, rowTop)
                layout.draw(canvas)
                canvas.restore()

                if (dateTag != null) {
                    canvas.drawText(dateTag, padX + 20f, rowTop + layout.height + 22f, itemDatePaint)
                }

                val valY = rowTop + 23f
                canvas.drawText(Formatters.formatQty(item.quantity), colQtyX, valY, itemValPaint)
                canvas.drawText(Formatters.formatAmount(item.unitPrice), colRateX, valY, itemValPaint)
                canvas.drawText(Formatters.formatAmount(item.total), colTotalX, valY, itemTotalPaint)

                val extraDate = if (dateTag != null) dateTagHeight else 0f
                y += layout.height + extraDate + 44f
                canvas.drawLine(padX, y, width - padX, y, linePaint)
            }
        }

        // Flow totals, notes, and footer directly beneath the items list (auto-sized height)
        val footerLineY = height - 88f
        val bottomBlockStartY = y + 36f
        canvas.drawLine(padX, bottomBlockStartY - 22f, width - padX, bottomBlockStartY - 22f, linePaint)

        var blockY = bottomBlockStartY
        if (notesLayout != null) {
            canvas.drawText("Notes", padX, blockY + 18f, boldPaint)
            blockY += 32f
            canvas.save()
            canvas.translate(padX, blockY)
            notesLayout.draw(canvas)
            canvas.restore()
            blockY += notesLayout.height + 32f
        }

        if (hasPaymentBox) {
            val boxH = 44f + paymentLinesCount * 32f + 16f
            val boxRect = RectF(padX, blockY, width - padX, blockY + boxH)
            canvas.drawRoundRect(boxRect, 12f, 12f, headerBgPaint)
            canvas.drawRoundRect(boxRect, 12f, 12f, badgeBorderPaint)
            val leftX = padX + 20f
            val rightX = width - padX - 20f
            canvas.drawText("PAYMENT DETAILS", leftX, blockY + 30f, labelPaint)
            val detailsStartY = blockY + 62f
            if (bill.paymentBankName.isNotBlank()) {
                val bankY = if (rightPaymentLinesCount == 2) detailsStartY + 15f else detailsStartY
                canvas.drawText(bill.paymentBankName, leftX, bankY, boldPaint)
            }
            var ry = detailsStartY
            if (bill.paymentAccountTitle.isNotBlank()) {
                canvas.drawText(bill.paymentAccountTitle, rightX, ry, rightSub)
                ry += 32f
            }
            if (bill.paymentAccountNumber.isNotBlank()) {
                canvas.drawText(bill.paymentAccountNumber, rightX, ry, rightBold)
            }
            blockY += boxH + 24f
        }

        // Full-width totals block matching the on-screen bill preview
        val totalsStartY = blockY + 16f
        var rightY = totalsStartY
        canvas.drawText("Sub-total", padX, rightY, subPaint)
        canvas.drawText(Formatters.formatRs(bill.subtotal), width - padX, rightY, rightBold)
        if (bill.taxPercent > 0.0) {
            rightY += 40f
            canvas.drawText("Tax (${Formatters.formatQty(bill.taxPercent)}%)", padX, rightY, subPaint)
            canvas.drawText(
                Formatters.formatRs(bill.subtotal * bill.taxPercent / 100.0),
                width - padX,
                rightY,
                rightBold
            )
        }
        if (bill.discountPercent > 0.0) {
            rightY += 40f
            canvas.drawText("Discount (${Formatters.formatQty(bill.discountPercent)}%)", padX, rightY, subPaint)
            canvas.drawText(
                "-${Formatters.formatRs(bill.subtotal * bill.discountPercent / 100.0)}",
                width - padX,
                rightY,
                rightBold
            )
        }
        val alreadyPaid = if (bill.taxPercent == 0.0 && bill.discountPercent == 0.0) {
            (bill.subtotal - bill.grandTotal).takeIf { it > 0.01 } ?: 0.0
        } else 0.0
        if (alreadyPaid > 0.0) {
            rightY += 40f
            canvas.drawText("Already Paid", padX, rightY, subPaint)
            canvas.drawText("-${Formatters.formatRs(alreadyPaid)}", width - padX, rightY, rightBold)
        }
        rightY += 28f
        canvas.drawLine(padX, rightY, width - padX, rightY, inkRulePaint)
        rightY += 50f
        canvas.drawText(
            when {
                bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST && isPaid -> "Total Paid"
                bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST -> "Balance Due"
                else -> "Grand Total"
            },
            padX,
            rightY,
            totalPaint
        )
        canvas.drawText(Formatters.formatRs(bill.grandTotal), width - padX, rightY, totalRight)

        // Footer bar
        canvas.drawLine(padX, footerLineY, width - padX, footerLineY, linePaint)
        canvas.drawText("Digital Khata", padX, height - 48f, mutedPaint)
        canvas.drawText(Formatters.formatDateTime(bill.timestamp), width - padX, height - 48f, rightMuted)

        return bitmap
    }

    fun invoiceImageBytes(
        business: BusinessEntity,
        bill: BillEntity,
        items: List<BillItemEntity>,
        isPaid: Boolean = false,
        isSupplierParty: Boolean = false
    ): ByteArray {
        val bitmap = renderInvoiceBitmap(business, bill, items, isPaid, isSupplierParty)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    fun prepareInvoiceImageFile(
        context: Context,
        business: BusinessEntity,
        bill: BillEntity,
        items: List<BillItemEntity>,
        isPaid: Boolean = false,
        isSupplierParty: Boolean = false
    ): File {
        val bytes = invoiceImageBytes(business, bill, items, isPaid, isSupplierParty)
        val filePrefix = if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) "total" else "invoice"
        val file = File(sharedDir(context), "${filePrefix}_${bill.billNumber}.png")
        file.writeBytes(bytes)
        return file
    }

    fun sharePreparedFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        shareFile(context, file, mimeType, chooserTitle)
    }

    /**
     * Saves the PNG invoice directly to Pictures/DigitalKhata on Android 10+ (zero permissions).
     * Returns the saved path label on success, or null on Android 7-9 so caller launches CreateDocument.
     */
    fun saveInvoiceImageToGallery(
        context: Context,
        business: BusinessEntity,
        bill: BillEntity,
        items: List<BillItemEntity>,
        isPaid: Boolean = false,
        isSupplierParty: Boolean = false
    ): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val bytes = invoiceImageBytes(business, bill, items, isPaid, isSupplierParty)
        val fileLabel = if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) "Total" else "Invoice"
        val fileName = "DigitalKhata_${fileLabel}_${bill.billNumber}_${System.currentTimeMillis() % 10000}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DigitalKhata")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return null
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Pictures/DigitalKhata/$fileName"
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null
        } catch (_: Exception) {
            false
        }
    }

    fun prepareBusinessCardFile(context: Context, business: BusinessEntity): File {
        val bitmap = renderBusinessCardBitmap(context, business)
        val file = File(sharedDir(context), "business_card_${business.id}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }

    fun shareBusinessCardImage(context: Context, business: BusinessEntity) {
        val file = prepareBusinessCardFile(context, business)
        shareFile(context, file, "image/png", "Share Business Card")
    }

    fun renderBusinessCardBitmap(context: Context, business: BusinessEntity): Bitmap {
        val width = BusinessCardLayout.CARD_WIDTH.toInt()
        val height = BusinessCardLayout.CARD_HEIGHT.toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val template = if (business.cardTemplate == 3 && business.cardBgPath.isNotBlank() && File(business.cardBgPath).exists()) {
            3
        } else {
            business.cardTemplate.coerceIn(0, 2)
        }
        val destRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val filterPaint = Paint(Paint.FILTER_BITMAP_FLAG)

        if (template == 3) {
            val customBg = decodeCardBackgroundBitmap(business.cardBgPath)
            if (customBg != null) {
                val targetAspect = width.toFloat() / height.toFloat()
                val srcAspect = customBg.width.toFloat() / customBg.height.toFloat()
                val srcRect = if (srcAspect > targetAspect) {
                    val cropW = (customBg.height * targetAspect).toInt()
                    val startX = ((customBg.width - cropW) / 2).coerceAtLeast(0)
                    Rect(startX, 0, startX + cropW, customBg.height)
                } else {
                    val cropH = (customBg.width / targetAspect).toInt()
                    val startY = ((customBg.height - cropH) / 2).coerceAtLeast(0)
                    Rect(0, startY, customBg.width, startY + cropH)
                }
                canvas.drawBitmap(customBg, srcRect, destRect, filterPaint)
                customBg.recycle()
            } else {
                canvas.drawColor(Color.parseColor("#1E293B"))
            }
            val scrimColor = if (business.cardLightText) {
                Color.argb(72, 15, 23, 42)
            } else {
                Color.argb(76, 255, 255, 255)
            }
            canvas.drawRect(destRect, Paint().apply { color = scrimColor })
        } else {
            val resId = when (template) {
                1 -> R.drawable.img_card_gold_wave
                2 -> R.drawable.img_card_navy_geo
                else -> R.drawable.img_card_mandala
            }
            val bg = BitmapFactory.decodeResource(context.resources, resId)
            canvas.drawBitmap(bg, Rect(0, 0, bg.width, bg.height), destRect, filterPaint)
            bg.recycle()
        }

        val isLightText = when (template) {
            2 -> true
            3 -> business.cardLightText
            else -> false
        }
        val primaryColor = when (template) {
            1 -> Color.parseColor("#8C5A16")
            2 -> Color.parseColor("#F5D08A")
            3 -> if (business.cardLightText) Color.WHITE else Color.parseColor("#111827")
            else -> Color.parseColor("#C83E1D")
        }
        val textColor = if (isLightText) Color.WHITE else Color.parseColor("#1F2937")
        val subColor = if (isLightText) Color.parseColor("#E2E8F0") else Color.parseColor("#475569")

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Draw Business Name centered at (hx, hy)
        val hx = BusinessCardLayout.headerCenterX(business, template) * width
        val hy = BusinessCardLayout.headerCenterY(business, template) * height
        val nameFm = namePaint.fontMetrics
        val nameH = nameFm.descent - nameFm.ascent
        val nameBaseY = hy - nameH / 2f - nameFm.ascent
        canvas.drawText(business.name, hx, nameBaseY, namePaint)

        // Draw user-added custom text items independently at their exact (x, y) coordinates
        val extraTexts = BusinessCardTextCodec.decode(business.cardExtraTextsJson)
        val extraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
        extraTexts.forEach { item ->
            extraPaint.color = if (item.isBold) textColor else subColor
            extraPaint.textSize = item.fontSize
            extraPaint.typeface = Typeface.create(
                Typeface.DEFAULT,
                if (item.isBold) Typeface.BOLD else Typeface.NORMAL
            )
            val lines = item.text.lines()
            val fm = extraPaint.fontMetrics
            val lineH = (fm.descent - fm.ascent) * 1.18f
            val totalH = lines.size * lineH
            val cx = item.x * width
            val topY = item.y * height - totalH / 2f
            lines.forEachIndexed { idx, line ->
                val baseY = topY + idx * lineH - fm.ascent
                canvas.drawText(line, cx, baseY, extraPaint)
            }
        }

        return bitmap
    }

    fun decodeCardBackgroundBitmap(path: String, maxDim: Int = 1440): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun saveCardBackgroundImage(context: Context, uri: Uri, businessId: Long, oldPath: String = ""): String? {
        return try {
            val dir = File(context.filesDir, "card_backgrounds")
            if (!dir.exists()) dir.mkdirs()

            // First read bounds to avoid loading huge bitmaps into memory
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > 1600) sample *= 2

            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null

            // Respect EXIF orientation on camera photos
            val rotationDegrees = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = android.media.ExifInterface(stream)
                    when (exif.getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }

            val finalBitmap = if (rotationDegrees != 0f) {
                val matrix = android.graphics.Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val file = File(dir, "card_${businessId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            finalBitmap.recycle()

            deleteCardBackgroundImage(context, oldPath)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteCardBackgroundImage(context: Context, path: String) {
        if (path.isBlank()) return
        try {
            val file = File(path)
            val dir = File(context.filesDir, "card_backgrounds")
            if (file.exists() && file.parentFile?.absolutePath == dir.absolutePath) {
                file.delete()
            }
        } catch (_: Exception) {
            // ignore cleanup errors
        }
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

object BusinessCardLayout {
    const val CARD_WIDTH = 1080f
    const val CARD_HEIGHT = 620f
    const val ASPECT_RATIO = CARD_WIDTH / CARD_HEIGHT
    const val BASE_FOOTER_RIGHT = 0.94f
    const val BASE_FOOTER_CENTER_Y = 0.875f

    fun baseHeaderX(templateIndex: Int): Float = if (templateIndex == 1) 0.61f else 0.50f

    fun baseHeaderY(templateIndex: Int): Float = when (templateIndex) {
        0 -> 0.66f
        1 -> 0.47f
        2 -> 0.48f
        else -> 0.44f
    }

    fun baseFooterLeft(templateIndex: Int): Float = if (templateIndex == 1) 0.29f else 0.06f

    fun headerCenterX(business: BusinessEntity, templateIndex: Int): Float =
        (baseHeaderX(templateIndex) + business.cardHeaderOffsetX).coerceIn(0.18f, 0.82f)

    fun headerCenterY(business: BusinessEntity, templateIndex: Int): Float =
        (baseHeaderY(templateIndex) + business.cardHeaderOffsetY).coerceIn(0.12f, 0.88f)

    fun isSplitFooter(business: BusinessEntity): Boolean =
        abs(business.cardFooterOffsetX) < 0.015f

    fun footerCenterX(business: BusinessEntity): Float =
        (0.50f + business.cardFooterOffsetX).coerceIn(0.18f, 0.82f)

    fun footerCenterY(business: BusinessEntity): Float =
        (BASE_FOOTER_CENTER_Y + business.cardFooterOffsetY).coerceIn(0.14f, 0.89f)
}
