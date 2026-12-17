package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.preferences.BusinessPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class ReceiptData(
    val payment: PaymentEntity,
    val order: ClothingOrderEntity,
    val customer: CustomerEntity,
    val business: BusinessPreferences
)

object ReceiptPdfGenerator {

    suspend fun generatePdfToFile(context: Context, receipt: ReceiptData): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }
            val safeReceipt = receipt.payment.receiptNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(dir, "Receipt_$safeReceipt.pdf")
            FileOutputStream(file).use { out ->
                val pdf = buildPdfDocument(receipt)
                try {
                    pdf.writeTo(out)
                } finally {
                    pdf.close()
                }
            }
            file
        }

    suspend fun writePdfToUri(context: Context, uri: Uri, receipt: ReceiptData) {
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open destination file")
            stream.use { out ->
                val pdf = buildPdfDocument(receipt)
                try {
                    pdf.writeTo(out)
                } finally {
                    pdf.close()
                }
            }
        }
    }

    fun shareReceiptPdf(context: Context, pdfFile: File, receipt: ReceiptData) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "${receipt.business.businessName} - Receipt ${receipt.payment.receiptNumber}"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "Payment receipt ${receipt.payment.receiptNumber} for Order ${receipt.order.orderNumber} (${receipt.customer.fullName})."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Receipt PDF"))
    }

    fun printReceipt(context: Context, receipt: ReceiptData) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "StitchPro_Receipt_${receipt.payment.receiptNumber}"
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var generatedFile: File? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val dir = File(context.cacheDir, "print").apply { if (!exists()) mkdirs() }
                    val file = File(dir, "$jobName.pdf")
                    FileOutputStream(file).use { out ->
                        val pdf = buildPdfDocument(receipt)
                        try {
                            pdf.writeTo(out)
                        } finally {
                            pdf.close()
                        }
                    }
                    generatedFile = file
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    val file = generatedFile
                    if (file == null || destination == null) {
                        callback?.onWriteFailed("Receipt file missing")
                        return
                    }
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            },
            PrintAttributes.Builder().build()
        )
    }

    private fun buildPdfDocument(receipt: ReceiptData): PdfDocument {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = pdf.startPage(pageInfo)
        drawReceipt(page.canvas, receipt)
        pdf.finishPage(page)
        return pdf
    }

    private fun drawReceipt(canvas: Canvas, receipt: ReceiptData) {
        val creamBg = Paint().apply { color = Color.parseColor("#FAF6F0") }
        canvas.drawRect(0f, 0f, 595f, 842f, creamBg)

        val headerBand = Paint().apply { color = Color.parseColor("#1C1B1A") }
        canvas.drawRect(0f, 0f, 595f, 145f, headerBand)

        val goldLine = Paint().apply {
            color = Color.parseColor("#C9A45C")
            strokeWidth = 3f
        }
        canvas.drawLine(0f, 145f, 595f, 145f, goldLine)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D4B06A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val headerRightPaint = Paint().apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        var textStartX = 40f
        val logoPath = receipt.business.businessLogoPath
        if (logoPath.isNotBlank() && File(logoPath).exists()) {
            runCatching {
                val bmp = BitmapFactory.decodeFile(logoPath)
                if (bmp != null) {
                    val dst = RectF(40f, 34f, 108f, 102f)
                    canvas.drawBitmap(bmp, null, dst, null)
                    bmp.recycle()
                    textStartX = 124f
                }
            }
        }

        canvas.drawText(receipt.business.businessName.uppercase(), textStartX, 62f, titlePaint)
        if (receipt.business.businessPhone.isNotBlank()) {
            canvas.drawText("Tel: ${receipt.business.businessPhone}", textStartX, 86f, subtitlePaint)
        }
        if (receipt.business.businessAddress.isNotBlank()) {
            canvas.drawText(receipt.business.businessAddress.take(55), textStartX, 106f, subtitlePaint)
        }

        canvas.drawText("OFFICIAL RECEIPT", 555f, 62f, headerRightPaint)
        canvas.drawText(receipt.payment.receiptNumber, 555f, 84f, subtitlePaint.apply {
            textAlign = Paint.Align.RIGHT
            textSize = 13f
        })
        canvas.drawText(
            Formatters.formatDate(receipt.payment.paymentDate),
            555f,
            106f,
            subtitlePaint.apply { textSize = 11f }
        )

        val cardPaint = Paint().apply { color = Color.WHITE }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#E4DDD0")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val cardRect = RectF(36f, 175f, 559f, 740f)
        canvas.drawRoundRect(cardRect, 14f, 14f, cardPaint)
        canvas.drawRoundRect(cardRect, 14f, 14f, borderPaint)

        val labelPaint = Paint().apply {
            color = Color.parseColor("#6E655B")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#1C1B1A")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val boldValuePaint = Paint().apply {
            color = Color.parseColor("#1C1B1A")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        var y = 215f
        canvas.drawText("BILLED TO", 64f, y, labelPaint)
        canvas.drawText("ORDER REFERENCE", 330f, y, labelPaint)
        y += 22f
        canvas.drawText(receipt.customer.fullName, 64f, y, boldValuePaint)
        canvas.drawText(receipt.order.orderNumber, 330f, y, boldValuePaint)
        y += 20f
        canvas.drawText(receipt.customer.phoneNumber, 64f, y, valuePaint)
        canvas.drawText("${receipt.order.clothingCategory} (${receipt.order.outfitCount}x)", 330f, y, valuePaint)

        y += 24f
        val divider = Paint().apply { color = Color.parseColor("#EFE7DA"); strokeWidth = 1.5f }
        canvas.drawLine(64f, y, 531f, y, divider)

        y += 30f
        canvas.drawText("GARMENT & FABRIC DESCRIPTION", 64f, y, labelPaint)
        y += 22f
        val desc = "${receipt.order.clothingCategory} • ${receipt.order.fabricType} (${receipt.order.fabricColor})"
        canvas.drawText(desc.take(65), 64f, y, boldValuePaint)
        if (receipt.order.designDescription.isNotBlank()) {
            y += 20f
            canvas.drawText(receipt.order.designDescription.take(72), 64f, y, valuePaint)
        }

        y += 34f
        canvas.drawLine(64f, y, 531f, y, divider)

        val curr = receipt.business.currencySymbol
        val rightVal = Paint(boldValuePaint).apply { textAlign = Paint.Align.RIGHT }
        val rightLabel = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }

        y += 36f
        canvas.drawText("Payment Type", 64f, y, valuePaint)
        canvas.drawText(receipt.payment.paymentType, 531f, y, rightLabel)

        y += 28f
        canvas.drawText("Payment Method", 64f, y, valuePaint)
        canvas.drawText(receipt.payment.paymentMethod, 531f, y, rightLabel)

        y += 34f
        canvas.drawLine(64f, y, 531f, y, divider)

        y += 36f
        canvas.drawText("Total Sewing Charge", 64f, y, valuePaint)
        canvas.drawText(Formatters.formatCurrency(receipt.order.sewingCharge, curr), 531f, y, rightVal)

        y += 32f
        canvas.drawText("Amount Paid (This Receipt)", 64f, y, boldValuePaint)
        canvas.drawText(
            Formatters.formatCurrency(receipt.payment.amount, curr),
            531f,
            y,
            Paint(rightVal).apply { color = Color.parseColor("#2E6F4E"); textSize = 16f }
        )

        y += 32f
        canvas.drawText("Total Paid to Date", 64f, y, valuePaint)
        canvas.drawText(Formatters.formatCurrency(receipt.order.depositPaid, curr), 531f, y, rightLabel)

        y += 36f
        val balanceBox = Paint().apply { color = Color.parseColor("#FAF6F0") }
        canvas.drawRoundRect(RectF(64f, y - 22f, 531f, y + 20f), 10f, 10f, balanceBox)
        canvas.drawText("OUTSTANDING BALANCE", 80f, y + 4f, labelPaint)
        val balColor = if (receipt.order.outstandingBalance > 0) "#B33A3A" else "#2E6F4E"
        canvas.drawText(
            Formatters.formatCurrency(receipt.order.outstandingBalance, curr),
            515f,
            y + 5f,
            Paint(rightVal).apply { color = Color.parseColor(balColor); textSize = 16f }
        )

        if (!receipt.payment.notes.isNullOrBlank()) {
            y += 48f
            canvas.drawText("NOTES", 64f, y, labelPaint)
            y += 18f
            canvas.drawText(receipt.payment.notes.take(70), 64f, y, valuePaint)
        }

        val footerPaint = Paint().apply {
            color = Color.parseColor("#7A7065")
            textSize = 10.5f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(
            "Thank you for trusting ${receipt.business.businessName}.",
            297.5f,
            785f,
            footerPaint
        )
        canvas.drawText(
            "Generated offline by StitchPro • Your Fashion Business, Organised.",
            297.5f,
            803f,
            footerPaint
        )
    }
}
