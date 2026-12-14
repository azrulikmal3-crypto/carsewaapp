package com.example.print

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.graphics.pdf.PdfDocument
import com.example.data.RentalAgreement
import com.example.data.RentalTerms
import com.example.data.SignatureCodec
import com.example.data.formatRm
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.io.IOException

object RentalMemorandumPrinter {

    fun generatePdfBytes(agreement: RentalAgreement): ByteArray {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        drawMemorandumPage(
            page.canvas,
            pageInfo.pageWidth.toFloat(),
            pageInfo.pageHeight.toFloat(),
            agreement
        )
        pdfDocument.finishPage(page)
        return ByteArrayOutputStream().use { baos ->
            pdfDocument.writeTo(baos)
            pdfDocument.close()
            baos.toByteArray()
        }
    }

    fun printAgreement(context: Context, agreement: RentalAgreement) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Rental_Memorandum_${agreement.serialNumber}"
        printManager.print(
            jobName,
            MemorandumPrintAdapter(context, agreement),
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
        )
    }

    private class MemorandumPrintAdapter(
        private val context: Context,
        private val agreement: RentalAgreement
    ) : PrintDocumentAdapter() {

        private var pdfDocument: PrintedPdfDocument? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            pdfDocument = PrintedPdfDocument(context, newAttributes)
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("Memorandum_${agreement.serialNumber}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val doc = pdfDocument ?: return
            val page = doc.startPage(0)
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                doc.close()
                pdfDocument = null
                return
            }
            drawMemorandumPage(page.canvas, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat(), agreement)
            doc.finishPage(page)

            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    doc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: IOException) {
                callback.onWriteFailed(e.toString())
            } finally {
                doc.close()
                pdfDocument = null
            }
        }

        override fun onFinish() {
            pdfDocument?.close()
            pdfDocument = null
        }
    }

    private fun drawMemorandumPage(
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        a: RentalAgreement
    ) {
        val margin = 28f
        val contentW = pageW - margin * 2

        val navy = Color.rgb(16, 42, 67)
        val slate = Color.rgb(72, 101, 129)
        val borderColor = Color.rgb(188, 204, 220)
        val tintBg = Color.rgb(240, 244, 248)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(197, 48, 48)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintBg
            style = Paint.Style.FILL
        }

        var y = margin + 12f
        canvas.drawText("MEMORANDUM FOR RENTAL AGREEMENT", margin, y, titlePaint)
        canvas.drawText("NO. ${a.serialNumber}", pageW - margin, y, serialPaint)
        y += 12f
        canvas.drawText("CAR, MPV, VAN, MOTORBIKE OR VEHICLE  |  STATUS: ${a.status}", margin, y, subtitlePaint)
        y += 8f

        // Helper to draw a bordered cell
        fun drawCell(x: Float, top: Float, w: Float, h: Float, label: String, value: String, highlight: Boolean = false) {
            if (highlight) canvas.drawRect(x, top, x + w, top + h, fillPaint)
            canvas.drawRect(x, top, x + w, top + h, boxPaint)
            canvas.drawText(label, x + 5f, top + 10f, labelPaint)
            canvas.drawText(value.take(48), x + 5f, top + 22f, if (highlight) boldValuePaint else valuePaint)
        }

        val rowH = 28f
        // Row 1: Name + Year
        drawCell(margin, y, contentW * 0.72f, rowH, "Name / Nama", a.hirerName)
        drawCell(margin + contentW * 0.72f, y, contentW * 0.28f, rowH, "Tahun / Year", a.yearText)
        y += rowH

        // Row 2: Address + IC/Tel
        drawCell(margin, y, contentW * 0.56f, rowH, "Address / Alamat", a.hirerAddress)
        drawCell(margin + contentW * 0.56f, y, contentW * 0.22f, rowH, "I/C / Passport No.", a.icOrPassportNo)
        drawCell(margin + contentW * 0.78f, y, contentW * 0.22f, rowH, "Telephone No.", a.telephoneNo)
        y += rowH

        // Row 3: Hotel + Room + License + Class
        drawCell(margin, y, contentW * 0.34f, rowH, "Hotel / Penginapan", a.hotelName.ifBlank { "-" })
        drawCell(margin + contentW * 0.34f, y, contentW * 0.16f, rowH, "Room / No. Bilik", a.roomNo.ifBlank { "-" })
        drawCell(margin + contentW * 0.50f, y, contentW * 0.32f, rowH, "Driving License / No. Lesen", a.drivingLicenseNo.ifBlank { "-" })
        drawCell(margin + contentW * 0.82f, y, contentW * 0.18f, rowH, "Class / Kelas", a.licenseClass.ifBlank { "-" })
        y += rowH

        // Row 4: Taken + Return + Days
        drawCell(margin, y, contentW * 0.42f, rowH, "Taken / Ambil (Date & Time)", "${a.takenDate} ${a.takenTime}".trim())
        drawCell(margin + contentW * 0.42f, y, contentW * 0.42f, rowH, "Return / Kembali (Date & Time)", "${a.returnDate} ${a.returnTime}".trim())
        drawCell(margin + contentW * 0.84f, y, contentW * 0.16f, rowH, "Hari / Days", a.days.toString(), highlight = true)
        y += rowH

        // Row 5: Vehicle + Reg No + Rate + Deposit + Total
        val vehicleDesc = listOf(a.categoryEnum().labelEn, a.vehicleModel).filter { it.isNotBlank() }.joinToString(" - ")
        drawCell(margin, y, contentW * 0.34f, rowH, "Type of Vehicle / Jenis Kenderaan", vehicleDesc)
        drawCell(margin + contentW * 0.34f, y, contentW * 0.18f, rowH, "Reg. No. / No. Kereta", a.registrationNo.uppercase(), highlight = true)
        drawCell(margin + contentW * 0.52f, y, contentW * 0.16f, rowH, "Rate / Day", formatRm(a.dailyRateRm))
        drawCell(margin + contentW * 0.68f, y, contentW * 0.16f, rowH, "Deposit / Cagaran", formatRm(a.depositRm))
        drawCell(margin + contentW * 0.84f, y, contentW * 0.16f, rowH, "Total / Jumlah", formatRm(a.totalRm), highlight = true)
        y += rowH

        // Row 6: Notes & Late fee
        val notesCombined = buildString {
            if (a.lateHours > 0 || a.lateFeeRm > 0.0) {
                append("Late ${a.lateHours}h (${formatRm(a.lateFeeRm)}). ")
            }
            append(a.notes.ifBlank { "-" })
        }
        drawCell(margin, y, contentW, rowH, "Notes / Nota", notesCombined)
        y += rowH + 10f

        // Terms Header
        canvas.drawText("Syarat-syarat / Terms & Conditions", margin, y + 8f, boldValuePaint)
        y += 14f

        val clausePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 7.4f
        }
        for (clause in RentalTerms.clauses) {
            val text = "${clause.number}. ${clause.textMs}  ${clause.textEn}"
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, clausePaint, contentW.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.0f, 1.05f)
                .build()
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        y += 6f
        val ackText = if (a.termsAccepted) {
            "[✓] Saya difahamkan dan setujui semua lapan (syarat-syarat) tertulis di atas borang ini / I acknowledge and agree all eight (terms & conditions) written above."
        } else {
            "[ ] Terms acknowledgement pending."
        }
        val ackLayout = StaticLayout.Builder.obtain(ackText, 0, ackText.length, clausePaint, contentW.toInt()).build()
        canvas.save()
        canvas.translate(margin, y)
        ackLayout.draw(canvas)
        canvas.restore()
        y += ackLayout.height + 10f

        // Signature boxes near bottom
        val sigBoxW = (contentW - 16f) / 2f
        val sigBoxH = (pageH - margin - y).coerceIn(64f, 96f)
        drawSignatureBox(canvas, margin, y, sigBoxW, sigBoxH, "Tandatangan Penyewa / Signature of Hirer", a.hirerSignature, boxPaint, labelPaint)
        drawSignatureBox(canvas, margin + sigBoxW + 16f, y, sigBoxW, sigBoxH, "Authorised Signature (${a.authorisedName.ifBlank { "Staff" }})", a.authorisedSignature, boxPaint, labelPaint)
    }

    private fun drawSignatureBox(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        encoded: String,
        boxPaint: Paint,
        labelPaint: Paint
    ) {
        canvas.drawRect(x, y, x + w, y + h, boxPaint)
        canvas.drawText(label, x + 6f, y + 11f, labelPaint)

        val strokes = SignatureCodec.decodeStrokes(encoded)
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 31, 51)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val padX = x + 10f
        val padY = y + 16f
        val drawW = w - 20f
        val drawH = h - 22f
        strokes.forEach { stroke ->
            if (stroke.size > 1) {
                val path = Path().apply {
                    moveTo(padX + stroke[0].x * drawW, padY + stroke[0].y * drawH)
                    for (i in 1 until stroke.size) {
                        lineTo(padX + stroke[i].x * drawW, padY + stroke[i].y * drawH)
                    }
                }
                canvas.drawPath(path, inkPaint)
            }
        }
    }
}
